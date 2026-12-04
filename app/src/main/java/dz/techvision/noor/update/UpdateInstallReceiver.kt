package dz.techvision.noor.update

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.pm.PackageInstaller
import android.util.Log

/**
 * Receives the outcome of a [PackageInstaller] session.
 *
 * When Android asks the user to confirm, the pending intent is launched from
 * here. Success and failure are forwarded to the update manager so the UI can
 * stop claiming "installing…" and, on success, re-verify the installed
 * version before unlocking the app.
 */
class UpdateInstallReceiver : BroadcastReceiver() {

    override fun onReceive(context: Context, intent: Intent?) {
        if (intent == null) return
        val status = intent.getIntExtra(PackageInstaller.EXTRA_STATUS, PackageInstaller.STATUS_FAILURE)

        when (status) {
            PackageInstaller.STATUS_PENDING_USER_ACTION -> {
                @Suppress("DEPRECATION")
                val confirm = intent.getParcelableExtra<Intent>(Intent.EXTRA_INTENT)
                confirm?.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                if (confirm != null) {
                    runCatching { context.startActivity(confirm) }
                }
            }

            PackageInstaller.STATUS_SUCCESS -> {
                UpdateInstallBus.publish(null)
            }

            else -> {
                val message = intent.getStringExtra(PackageInstaller.EXTRA_STATUS_MESSAGE)
                    ?: "installer reported status $status"
                Log.w(TAG, "Update installation failed: $message")
                UpdateInstallBus.publish(message)
            }
        }
    }

    companion object {
        const val ACTION_INSTALL_STATUS = "dz.techvision.noor.action.INSTALL_STATUS"
        const val EXTRA_SESSION_ID = "session_id"
        private const val TAG = "NoorUpdateInstall"
    }
}

/**
 * Minimal process-wide channel from the receiver to the update manager.
 *
 * The receiver is instantiated by the framework, so it cannot hold the
 * manager; the manager subscribes to this bus instead.
 */
object UpdateInstallBus {
    private val listeners = mutableListOf<(String?) -> Unit>()

    fun subscribe(listener: (String?) -> Unit) {
        synchronized(listeners) { listeners.add(listener) }
    }

    fun unsubscribe(listener: (String?) -> Unit) {
        synchronized(listeners) { listeners.remove(listener) }
    }

    fun publish(message: String?) {
        val snapshot = synchronized(listeners) { listeners.toList() }
        snapshot.forEach { it(message) }
    }
}
