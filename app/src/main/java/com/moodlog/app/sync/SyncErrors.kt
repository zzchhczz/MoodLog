package com.moodlog.app.sync

import android.content.Context
import com.moodlog.app.R
import net.schmizz.sshj.userauth.UserAuthException
import java.net.NoRouteToHostException
import java.net.SocketException
import java.net.SocketTimeoutException
import java.net.UnknownHostException
import javax.net.ssl.SSLException

/** Приводит любое исключение (в т.ч. из цепочки cause) к SyncException с понятным видом ошибки. */
fun classifySyncError(e: Throwable): SyncException {
    var t: Throwable? = e
    var depth = 0
    while (t != null && depth++ < 6) {
        when (t) {
            is SyncException -> return t
            is WrongPassphraseException -> return SyncException(SyncError.PASSPHRASE_WRONG, null, t)
            is UnknownHostException -> return SyncException(SyncError.HOST, t.message, t)
            is SocketTimeoutException -> return SyncException(SyncError.TIMEOUT, t.message, t)
            is SSLException -> return SyncException(SyncError.TLS, t.message, t)
            is UserAuthException -> return SyncException(SyncError.AUTH, t.message, t)
            is NoRouteToHostException, is SocketException -> return SyncException(SyncError.NETWORK, t.message, t)
        }
        t = t.cause
    }
    return SyncException(SyncError.OTHER, e.message ?: e.javaClass.simpleName, e)
}

fun syncErrorText(ctx: Context, e: SyncException): String = when (e.kind) {
    SyncError.CONFIG -> ctx.getString(R.string.sync_err_config)
    SyncError.NO_NETWORK -> ctx.getString(R.string.sync_err_no_network)
    SyncError.WIFI_ONLY -> ctx.getString(R.string.sync_err_wifi)
    SyncError.HOST -> ctx.getString(R.string.sync_err_host)
    SyncError.NETWORK -> ctx.getString(R.string.sync_err_network)
    SyncError.TIMEOUT -> ctx.getString(R.string.sync_err_timeout)
    SyncError.AUTH -> ctx.getString(R.string.sync_err_auth)
    SyncError.TLS -> ctx.getString(R.string.sync_err_tls, e.detail ?: "")
    SyncError.HOSTKEY -> ctx.getString(R.string.sync_err_hostkey)
    SyncError.PASSPHRASE_REQUIRED -> ctx.getString(R.string.sync_err_pass_required)
    SyncError.PASSPHRASE_WRONG -> ctx.getString(R.string.sync_err_pass_wrong)
    SyncError.ENC_ON_SERVER -> ctx.getString(R.string.sync_err_enc_on_server)
    SyncError.ENC_OFF_SERVER -> ctx.getString(R.string.sync_err_enc_off_server)
    SyncError.SCHEMA -> ctx.getString(R.string.sync_err_schema)
    SyncError.BUSY -> ctx.getString(R.string.sync_err_busy)
    SyncError.OTHER -> ctx.getString(R.string.sync_err_other, e.detail ?: "")
}
