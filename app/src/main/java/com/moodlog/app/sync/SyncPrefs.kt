package com.moodlog.app.sync

import android.content.Context
import android.content.SharedPreferences
import androidx.security.crypto.EncryptedSharedPreferences
import androidx.security.crypto.MasterKey
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import javax.inject.Inject
import javax.inject.Singleton

enum class SyncProtocol(val defaultPort: Int, val label: String) { FTP(21, "FTP"), FTPS(21, "FTPS"), SFTP(22, "SFTP") }

data class SyncConfig(
    val protocol: SyncProtocol = SyncProtocol.SFTP,
    val host: String = "",
    val port: Int = 22,
    val user: String = "",
    val password: String = "",
    val remoteDir: String = "/moodlog/",
    val encrypt: Boolean = true,
    val passphrase: String = "",
    val autoOnSave: Boolean = true,
    val autoOnLaunch: Boolean = true,
    val periodic: Boolean = false,
    val periodHours: Int = 12,
    val wifiOnly: Boolean = true,
) {
    /** Папка с ведущим и замыкающим «/». */
    val dir: String
        get() {
            var d = remoteDir.trim().replace('\\', '/')
            if (!d.startsWith("/")) d = "/$d"
            if (!d.endsWith("/")) d += "/"
            return d.replace(Regex("/+"), "/")
        }
    val isConfigured: Boolean get() = host.isNotBlank() && user.isNotBlank() && password.isNotEmpty() && port in 1..65535

    override fun toString() = "SyncConfig(${protocol.label} $user@$host:$port$dir)" // без паролей в логах
}

data class SyncStatus(val lastSyncAt: Long = 0, val lastError: String? = null, val lastInfo: String? = null)

/** Все настройки синхронизации (включая логин, пароль и парольную фразу) — в EncryptedSharedPreferences (ключ в Android Keystore). */
@Singleton
class SyncPrefs @Inject constructor(@ApplicationContext private val ctx: Context) {
    private companion object { const val FILE = "moodlog_sync_secure" }

    private val sp: SharedPreferences by lazy {
        try { build() } catch (e: Exception) { ctx.deleteSharedPreferences(FILE); build() } // повреждённый Keystore: начинаем с чистого листа
    }
    private fun build(): SharedPreferences = EncryptedSharedPreferences.create(
        ctx, FILE, MasterKey.Builder(ctx).setKeyScheme(MasterKey.KeyScheme.AES256_GCM).build(),
        EncryptedSharedPreferences.PrefKeyEncryptionScheme.AES256_SIV, EncryptedSharedPreferences.PrefValueEncryptionScheme.AES256_GCM,
    )

    private val _status = MutableStateFlow(SyncStatus())
    val status: StateFlow<SyncStatus> = _status.asStateFlow()

    fun read(): SyncConfig {
        val d = SyncConfig()
        val proto = runCatching { SyncProtocol.valueOf(sp.getString("protocol", d.protocol.name)!!) }.getOrDefault(d.protocol)
        return SyncConfig(
            proto, sp.getString("host", "")!!, sp.getInt("port", proto.defaultPort), sp.getString("user", "")!!, sp.getString("password", "")!!,
            sp.getString("dir", d.remoteDir)!!, sp.getBoolean("encrypt", d.encrypt), sp.getString("passphrase", "")!!,
            sp.getBoolean("auto_save", d.autoOnSave), sp.getBoolean("auto_launch", d.autoOnLaunch), sp.getBoolean("periodic", d.periodic),
            sp.getInt("period_h", d.periodHours), sp.getBoolean("wifi_only", d.wifiOnly),
        )
    }

    /** Если сменился сервер (протокол/хост/порт/папка) — «первая синхронизация» нужна заново. */
    fun save(c: SyncConfig) {
        val old = read()
        val moved = old.protocol != c.protocol || old.host.trim() != c.host.trim() || old.port != c.port || old.dir != c.dir
        sp.edit()
            .putString("protocol", c.protocol.name).putString("host", c.host.trim()).putInt("port", c.port)
            .putString("user", c.user.trim()).putString("password", c.password).putString("dir", c.remoteDir.trim())
            .putBoolean("encrypt", c.encrypt).putString("passphrase", c.passphrase)
            .putBoolean("auto_save", c.autoOnSave).putBoolean("auto_launch", c.autoOnLaunch).putBoolean("periodic", c.periodic)
            .putInt("period_h", c.periodHours).putBoolean("wifi_only", c.wifiOnly)
            .apply()
        if (moved) { sp.edit().putLong("last_sync", 0).remove("last_error").remove("last_info").apply(); refreshStatus() }
    }

    /** Была ли успешная синхронизация с текущим сервером. */
    val initialized: Boolean get() = sp.getLong("last_sync", 0) > 0

    fun refreshStatus() {
        _status.value = SyncStatus(sp.getLong("last_sync", 0), sp.getString("last_error", null), sp.getString("last_info", null))
    }

    fun markSuccess(at: Long, info: String?) {
        sp.edit().putLong("last_sync", at).remove("last_error").putString("last_info", info).apply(); refreshStatus()
    }

    fun markError(message: String) { sp.edit().putString("last_error", message).apply(); refreshStatus() }

    // Доверенный отпечаток ключа SFTP-сервера (TOFU: запоминаем при первом подключении).
    fun hostKey(host: String, port: Int): String? = sp.getString("hostkey:${host.lowercase()}:$port", null)
    fun setHostKey(host: String, port: Int, fp: String) { sp.edit().putString("hostkey:${host.lowercase()}:$port", fp).apply() }
    fun forgetHostKey(host: String, port: Int) { sp.edit().remove("hostkey:${host.lowercase()}:$port").apply() }
}
