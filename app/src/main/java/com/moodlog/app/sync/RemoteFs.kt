package com.moodlog.app.sync

import net.schmizz.sshj.SSHClient
import net.schmizz.sshj.common.SecurityUtils
import net.schmizz.sshj.sftp.SFTPClient
import net.schmizz.sshj.transport.verification.HostKeyVerifier
import net.schmizz.sshj.xfer.InMemorySourceFile
import org.apache.commons.net.ftp.FTP
import org.apache.commons.net.ftp.FTPClient
import org.apache.commons.net.ftp.FTPReply
import org.apache.commons.net.ftp.FTPSClient
import org.bouncycastle.jce.provider.BouncyCastleProvider
import java.io.ByteArrayInputStream
import java.io.ByteArrayOutputStream
import java.io.Closeable
import java.io.IOException
import java.io.InputStream
import java.security.PublicKey
import java.security.Security
import java.time.Duration

/** Минимальная файловая абстракция над удалённым сервером. Все вызовы блокирующие — только вне главного потока. Пути абсолютные. */
interface RemoteFs : Closeable {
    /** null, если файла нет. */
    fun read(path: String): ByteArray?
    /** Запись через временный файл + переименование (на сервере не остаётся «половинных» файлов). */
    fun write(path: String, bytes: ByteArray)
    fun delete(path: String)
    fun list(dir: String): List<String>
    fun mkdirs(dir: String)
}

object RemoteFactory {
    fun open(cfg: SyncConfig, prefs: SyncPrefs): RemoteFs = when (cfg.protocol) {
        SyncProtocol.SFTP -> SftpRemote(cfg, prefs.hostKey(cfg.host, cfg.port)) { prefs.setHostKey(cfg.host, cfg.port, it) }
        else -> FtpRemote(cfg)
    }
}

private const val CONNECT_TIMEOUT_MS = 15_000
private const val IO_TIMEOUT_MS = 30_000

/** FTP и FTPS (explicit TLS: AUTH TLS, PBSZ 0, PROT P). Сертификат сервера проверяется системой. */
class FtpRemote(cfg: SyncConfig) : RemoteFs {
    private val c: FTPClient = if (cfg.protocol == SyncProtocol.FTPS) FTPSClient("TLS", false) else FTPClient()

    init {
        try {
            c.connectTimeout = CONNECT_TIMEOUT_MS
            c.defaultTimeout = IO_TIMEOUT_MS
            c.controlEncoding = "UTF-8"
            c.connect(cfg.host, cfg.port)
            c.soTimeout = IO_TIMEOUT_MS
            c.setDataTimeout(Duration.ofMillis(IO_TIMEOUT_MS.toLong()))
            if (!FTPReply.isPositiveCompletion(c.replyCode)) throw SyncException(SyncError.NETWORK, "FTP ${c.replyString.trim()}")
            if (!c.login(cfg.user, cfg.password)) throw SyncException(SyncError.AUTH)
            if (c is FTPSClient) { c.execPBSZ(0); c.execPROT("P") }
            c.enterLocalPassiveMode()
            c.setFileType(FTP.BINARY_FILE_TYPE)
            c.bufferSize = 64 * 1024
        } catch (e: Throwable) {
            runCatching { c.disconnect() }
            throw e
        }
    }

    override fun read(path: String): ByteArray? {
        val out = ByteArrayOutputStream()
        if (!c.retrieveFile(path, out)) {
            if (c.replyCode == 550) return null
            throw IOException("FTP ${c.replyString.trim()}")
        }
        return out.toByteArray()
    }

    override fun write(path: String, bytes: ByteArray) {
        val tmp = "$path.tmp"
        if (!c.storeFile(tmp, ByteArrayInputStream(bytes))) throw IOException("FTP ${c.replyString.trim()}")
        c.deleteFile(path)
        if (!c.rename(tmp, path)) throw IOException("FTP ${c.replyString.trim()}")
    }

    override fun delete(path: String) { c.deleteFile(path) }

    override fun list(dir: String): List<String> =
        c.listNames(dir)?.map { it.substringAfterLast('/') }?.filter { it.isNotEmpty() && it != "." && it != ".." } ?: emptyList()

    override fun mkdirs(dir: String) {
        var p = ""
        for (s in dir.split('/').filter { it.isNotEmpty() }) {
            p += "/$s"
            if (!c.changeWorkingDirectory(p) && !c.makeDirectory(p)) throw IOException("FTP mkdir $p: ${c.replyString.trim()}")
        }
        c.changeWorkingDirectory("/")
    }

    override fun close() {
        runCatching { c.logout() }
        runCatching { c.disconnect() }
    }
}

/** SFTP (SSHJ). Ключ сервера: запоминается при первом подключении (TOFU), при несовпадении — ошибка HOSTKEY. */
class SftpRemote(cfg: SyncConfig, trustedFp: String?, onNewKey: (String) -> Unit) : RemoteFs {
    private val ssh = SSHClient()
    private val sftp: SFTPClient = try {
        ensureBouncyCastle()
        ssh.connectTimeout = CONNECT_TIMEOUT_MS
        ssh.timeout = IO_TIMEOUT_MS
        ssh.addHostKeyVerifier(object : HostKeyVerifier {
            override fun verify(hostname: String?, port: Int, key: PublicKey): Boolean {
                val fp = SecurityUtils.getFingerprint(key)
                if (trustedFp.isNullOrEmpty()) { onNewKey(fp); return true }
                if (trustedFp != fp) throw SyncException(SyncError.HOSTKEY, fp)
                return true
            }
            override fun findExistingAlgorithms(hostname: String?, port: Int): List<String> = emptyList()
        })
        ssh.connect(cfg.host, cfg.port)
        ssh.authPassword(cfg.user, cfg.password)
        ssh.connection.keepAlive.keepAliveInterval = 15
        ssh.newSFTPClient()
    } catch (e: Throwable) {
        runCatching { ssh.disconnect() }
        throw e
    }

    override fun read(path: String): ByteArray? {
        if (sftp.statExistence(path) == null) return null
        val out = ByteArrayOutputStream()
        sftp.open(path).use { f ->
            val buf = ByteArray(32 * 1024)
            var off = 0L
            while (true) {
                val n = f.read(off, buf, 0, buf.size)
                if (n < 0) break
                out.write(buf, 0, n)
                off += n
            }
        }
        return out.toByteArray()
    }

    override fun write(path: String, bytes: ByteArray) {
        val tmp = "$path.tmp"
        sftp.put(object : InMemorySourceFile() {
            override fun getName(): String = tmp.substringAfterLast('/')
            override fun getLength(): Long = bytes.size.toLong()
            override fun getInputStream(): InputStream = ByteArrayInputStream(bytes)
        }, tmp)
        if (sftp.statExistence(path) != null) sftp.rm(path)
        sftp.rename(tmp, path)
    }

    override fun delete(path: String) { if (sftp.statExistence(path) != null) sftp.rm(path) }

    override fun list(dir: String): List<String> {
        if (sftp.statExistence(dir) == null) return emptyList()
        return sftp.ls(dir).map { it.name }.filter { it.isNotEmpty() && it != "." && it != ".." }
    }

    override fun mkdirs(dir: String) { sftp.mkdirs(dir) }

    override fun close() {
        runCatching { sftp.close() }
        runCatching { ssh.disconnect() }
    }

    private companion object {
        /** В Android встроен урезанный BouncyCastle — подменяем полным (нужен SSHJ для ed25519/curve25519). */
        fun ensureBouncyCastle() {
            val cur = Security.getProvider("BC")
            if (cur == null || cur.javaClass != BouncyCastleProvider::class.java) {
                Security.removeProvider("BC")
                Security.insertProviderAt(BouncyCastleProvider(), 1)
            }
        }
    }
}
