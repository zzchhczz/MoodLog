package com.moodlog.app.sync

import android.content.Context
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import android.os.Build
import com.moodlog.app.R
import com.moodlog.app.data.DeviceIdProvider
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.util.Base64
import javax.crypto.SecretKey
import javax.inject.Inject
import javax.inject.Singleton

data class SyncResult(val ok: Boolean, val message: String, val retryable: Boolean, val skipped: Boolean = false)

/**
 * Синхронизация: lock → manifest → скачать data/таблицы.json → слить по uuid → медиа (скачать недостающее) → записать в БД →
 * загрузить изменившиеся таблицы и новые медиа → manifest → снять lock. Сеть — только в Dispatchers.IO, повторы с паузой.
 */
@Singleton
class SyncEngine @Inject constructor(
    @ApplicationContext private val ctx: Context,
    private val prefs: SyncPrefs,
    private val store: SyncStore,
    private val device: DeviceIdProvider,
    private val scheduler: SyncScheduler,
) {
    private companion object {
        const val LOCK_TIMEOUT_MS = 10 * 60_000L
        const val ATTEMPTS = 3
        val CHECK = "moodlog-check-v1".toByteArray()
    }

    private val mutex = Mutex()
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val _running = MutableStateFlow(false)
    val running: StateFlow<Boolean> = _running.asStateFlow()

    /** Запуск «в фоне» приложения: не прерывается при выходе с экрана. */
    fun syncAsync(mode: SyncMode = SyncMode.MERGE) { scope.launch { sync(mode, auto = false) } }

    suspend fun sync(mode: SyncMode, auto: Boolean): SyncResult = withContext(Dispatchers.IO) {
        if (!mutex.tryLock()) return@withContext SyncResult(true, "", false, skipped = true)
        _running.value = true
        try {
            prefs.refreshStatus()
            if (auto && !prefs.initialized) return@withContext SyncResult(true, "", false, skipped = true)
            val cfg = prefs.read()
            if (!cfg.isConfigured) throw SyncException(SyncError.CONFIG)
            if (cfg.encrypt && cfg.passphrase.isEmpty()) throw SyncException(SyncError.PASSPHRASE_REQUIRED)
            checkNetwork(cfg.wifiOnly)
            val info = withRetry { RemoteFactory.open(cfg, prefs).use { session(it, cfg, mode) } }
            prefs.markSuccess(System.currentTimeMillis(), info)
            scheduler.applyPeriodic()
            SyncResult(true, info ?: "", false)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Throwable) {
            val se = classifySyncError(e)
            val msg = syncErrorText(ctx, se)
            // Автозапуск без сети / без Wi-Fi — не ошибка: изменения копятся и уйдут позже (WorkManager ждёт сеть).
            if (!(auto && (se.kind == SyncError.NO_NETWORK || se.kind == SyncError.WIFI_ONLY))) prefs.markError(msg)
            SyncResult(false, msg, se.kind.retryable)
        } finally {
            _running.value = false
            mutex.unlock()
        }
    }

    /** «Проверить соединение»: подключение, вход, создание папки, пробная запись/удаление файла. */
    suspend fun test(cfg: SyncConfig): Pair<Boolean, String> = withContext(Dispatchers.IO) {
        try {
            if (!cfg.isConfigured) throw SyncException(SyncError.CONFIG)
            checkNetwork(false)
            RemoteFactory.open(cfg, prefs).use { fs ->
                fs.mkdirs(cfg.dir)
                val p = cfg.dir + ".moodlog_test"
                fs.write(p, "ok".toByteArray())
                fs.delete(p)
            }
            true to ctx.getString(R.string.sync_test_ok, cfg.dir)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Throwable) {
            false to syncErrorText(ctx, classifySyncError(e))
        }
    }

    private fun checkNetwork(wifiOnly: Boolean) {
        // TODO: ловить captive-portal — сейчас сеть без интернета считается нормальной
        val cm = ctx.getSystemService(ConnectivityManager::class.java)
        val net = cm?.activeNetwork ?: throw SyncException(SyncError.NO_NETWORK)
        val caps = cm.getNetworkCapabilities(net) ?: throw SyncException(SyncError.NO_NETWORK)
        if (!caps.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET)) throw SyncException(SyncError.NO_NETWORK)
        if (wifiOnly && !(caps.hasTransport(NetworkCapabilities.TRANSPORT_WIFI) || caps.hasTransport(NetworkCapabilities.TRANSPORT_ETHERNET)))
            throw SyncException(SyncError.WIFI_ONLY)
    }

    private fun <T> withRetry(block: () -> T): T {
        var i = 0
        while (true) {
            try {
                return block()
            } catch (e: CancellationException) {
                throw e
            } catch (e: Throwable) {
                val se = classifySyncError(e)
                if (!se.kind.retryable || ++i >= ATTEMPTS) throw se
                Thread.sleep(2000L * i)
            }
        }
    }

    // ---------- один сеанс ----------

    private fun session(fs: RemoteFs, cfg: SyncConfig, mode: SyncMode): String? {
        val dir = cfg.dir
        fs.mkdirs(dir + "data"); fs.mkdirs(dir + "media")
        acquireLock(fs, dir)
        try {
            val old = fs.read(dir + "manifest.json")?.let { runCatching { JSONObject(String(it)) }.getOrNull() }
            val (manifest, key) = resolveManifest(old, cfg)

            var remote = SyncData()
            for (t in SyncJson.TABLES) {
                val raw = fs.read("${dir}data/$t.json") ?: continue
                remote = SyncJson.decode(t, if (key != null) SyncCrypto.decrypt(key, raw) else raw, remote)
            }
            remote = remote.sorted()

            val snap = runBlocking { store.snapshot() }
            val local = if (mode == SyncMode.DOWNLOAD) SyncMerge.remoteWins(snap.data, remote) else snap.data
            val res = SyncMerge.merge(local, remote, ctx.getString(R.string.sync_conflict_label))
            val merged = res.data

            // Медиа: скачать недостающее до записи в БД.
            val remoteMedia = fs.list(dir + "media").toMutableSet()
            val refs = store.mediaRefs(merged)
            for ((d, ref) in refs) {
                if (snap.refToFile.containsKey(ref) || store.localFile(d, ref).exists() || ref !in remoteMedia) continue
                val raw = fs.read("${dir}media/$ref") ?: continue
                val f = store.localFile(d, ref)
                f.parentFile?.mkdirs()
                f.writeBytes(if (key != null) SyncCrypto.decrypt(key, raw) else raw)
            }

            runBlocking { store.apply(merged, snap, force = mode == SyncMode.DOWNLOAD) }

            // Выгрузка: только изменившиеся таблицы и ещё не загруженные медиа (имя = хеш, дубли не грузим).
            for (t in SyncJson.TABLES) {
                if (merged.rows(t) == remote.rows(t)) continue
                val plain = SyncJson.encode(t, merged)
                fs.write("${dir}data/$t.json", if (key != null) SyncCrypto.encrypt(key, plain) else plain)
            }
            for ((_, ref) in refs) {
                val f = snap.refToFile[ref] ?: continue
                if (ref in remoteMedia) continue
                val plain = f.readBytes()
                fs.write("${dir}media/$ref", if (key != null) SyncCrypto.encrypt(key, plain) else plain)
                remoteMedia += ref
            }

            val now = System.currentTimeMillis()
            val devices = manifest.optJSONObject("devices") ?: JSONObject().also { manifest.put("devices", it) }
            devices.put(device.deviceId, JSONObject().put("name", "${Build.MANUFACTURER} ${Build.MODEL}").put("lastSync", now))
            manifest.put("updatedAt", now)
            fs.write(dir + "manifest.json", manifest.toString().toByteArray())

            return if (res.dayConflicts > 0) ctx.getString(R.string.sync_info_conflicts, res.dayConflicts) else null
        } finally {
            releaseLock(fs, dir)
        }
    }

    private fun b64(b: ByteArray) = Base64.getEncoder().encodeToString(b)
    private fun unb64(s: String) = Base64.getDecoder().decode(s)

    private fun resolveManifest(old: JSONObject?, cfg: SyncConfig): Pair<JSONObject, SecretKey?> {
        if (old == null) {
            val m = JSONObject().put("app", "MoodLog").put("schema", SYNC_SCHEMA).put("encrypted", cfg.encrypt).put("devices", JSONObject())
            if (!cfg.encrypt) return m to null
            val salt = SyncCrypto.newSalt()
            val key = SyncCrypto.deriveKey(cfg.passphrase, salt, SyncCrypto.ITERATIONS)
            m.put("kdf", "PBKDF2WithHmacSHA256").put("iterations", SyncCrypto.ITERATIONS).put("salt", b64(salt)).put("check", b64(SyncCrypto.encrypt(key, CHECK)))
            return m to key
        }
        if (old.optInt("schema", 1) > SYNC_SCHEMA) throw SyncException(SyncError.SCHEMA)
        val enc = old.optBoolean("encrypted", false)
        if (enc && !cfg.encrypt) throw SyncException(SyncError.ENC_ON_SERVER)
        if (!enc && cfg.encrypt) throw SyncException(SyncError.ENC_OFF_SERVER)
        if (!enc) return old to null
        val key = SyncCrypto.deriveKey(cfg.passphrase, unb64(old.getString("salt")), old.getInt("iterations"))
        if (!SyncCrypto.decrypt(key, unb64(old.getString("check"))).contentEquals(CHECK)) throw WrongPassphraseException()
        return old to key
    }

    // ---------- sync.lock (с таймаутом) ----------

    private fun readLock(fs: RemoteFs, path: String): JSONObject? =
        fs.read(path)?.let { runCatching { JSONObject(String(it)) }.getOrNull() }

    private fun acquireLock(fs: RemoteFs, dir: String) {
        val path = dir + "sync.lock"
        val me = device.deviceId
        for (attempt in 0 until 4) {
            val cur = readLock(fs, path)
            val now = System.currentTimeMillis()
            val free = cur == null || cur.optString("device") == me || kotlin.math.abs(now - cur.optLong("ts")) > LOCK_TIMEOUT_MS
            if (free) {
                fs.write(path, JSONObject().put("device", me).put("ts", now).toString().toByteArray())
                Thread.sleep(400)
                if (readLock(fs, path)?.optString("device") == me) return
            }
            if (attempt < 3) Thread.sleep(3000)
        }
        throw SyncException(SyncError.BUSY)
    }

    private fun releaseLock(fs: RemoteFs, dir: String) {
        runCatching {
            val path = dir + "sync.lock"
            if (readLock(fs, path)?.optString("device") == device.deviceId) fs.delete(path)
        }
    }
}
