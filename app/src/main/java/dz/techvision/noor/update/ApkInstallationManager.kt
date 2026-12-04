package dz.techvision.noor.update

import android.content.Context
import android.content.Intent
import android.content.pm.PackageInstaller
import android.provider.Settings
import androidx.core.net.toUri
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File

/**
 * Installs a verified APK through Android's official [PackageInstaller].
 *
 * Nothing is installed silently: the session is committed with a
 * user-action PendingIntent, and Android shows its own confirmation dialog.
 * The app only ever claims success after re-reading the installed version.
 */
class ApkInstallationManager(private val context: Context) {

    fun canRequestPackageInstalls(): Boolean =
        context.packageManager.canRequestPackageInstalls()

    /** Settings screen where the user grants "install unknown apps". */
    fun unknownSourcesSettingsIntent(): Intent =
        Intent(
            Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES,
            "package:${context.packageName}".toUri(),
        ).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)

    suspend fun install(apk: File): InstallationFailure? = withContext(Dispatchers.IO) {
        if (!canRequestPackageInstalls()) return@withContext InstallationFailure.PermissionDenied
        if (!apk.isFile) return@withContext InstallationFailure.SessionFailed

        val installer = context.packageManager.packageInstaller
        val sessionId: Int = try {
            val params = PackageInstaller.SessionParams(
                PackageInstaller.SessionParams.MODE_FULL_INSTALL,
            ).apply {
                setAppPackageName(context.packageName)
                setSize(apk.length())
            }
            installer.createSession(params)
        } catch (t: Throwable) {
            return@withContext InstallationFailure.SessionFailed
        }

        try {
            installer.openSession(sessionId).use { session ->
                apk.inputStream().use { input ->
                    session.openWrite("noor-update.apk", 0L, apk.length()).use { output ->
                        input.copyTo(output)
                        session.fsync(output)
                    }
                }
                val callback = Intent(context, UpdateInstallReceiver::class.java)
                    .setAction(UpdateInstallReceiver.ACTION_INSTALL_STATUS)
                    .putExtra(UpdateInstallReceiver.EXTRA_SESSION_ID, sessionId)
                val pendingIntent = android.app.PendingIntent.getBroadcast(
                    context,
                    sessionId,
                    callback,
                    android.app.PendingIntent.FLAG_UPDATE_CURRENT or
                        android.app.PendingIntent.FLAG_MUTABLE,
                )
                session.commit(pendingIntent.intentSender)
            }
            null
        } catch (t: Throwable) {
            runCatching { installer.abandonSession(sessionId) }
            InstallationFailure.SessionFailed
        }
    }
}
