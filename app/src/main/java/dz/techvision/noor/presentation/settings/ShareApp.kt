package dz.techvision.noor.presentation.settings

import android.content.Context
import android.content.Intent
import android.widget.Toast
import dz.techvision.noor.R

/**
 * Shares NOOR through Android's own share sheet.
 *
 * A plain `ACTION_SEND` text intent is used so every installed messaging,
 * mail and social app can receive it; the OS chooser is the UI, and no custom
 * sharing surface is built.
 */
object ShareApp {

    /** The official NOOR page. */
    const val NOOR_PAGE_URL: String = "https://techvisiondz.com/Noor"

    fun share(context: Context) {
        val message = context.getString(R.string.share_message, NOOR_PAGE_URL)
        val send = Intent(Intent.ACTION_SEND).apply {
            type = "text/plain"
            putExtra(Intent.EXTRA_TEXT, message)
            putExtra(Intent.EXTRA_SUBJECT, context.getString(R.string.app_name))
        }
        val chooser = Intent.createChooser(send, context.getString(R.string.share_chooser_title))
        chooser.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        runCatching { context.startActivity(chooser) }
            .onFailure {
                Toast.makeText(
                    context,
                    context.getString(R.string.share_unavailable),
                    Toast.LENGTH_SHORT,
                ).show()
            }
    }
}
