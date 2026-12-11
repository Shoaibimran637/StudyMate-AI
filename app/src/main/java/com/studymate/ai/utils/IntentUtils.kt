package com.studymate.ai.utils

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.widget.Toast
import androidx.core.content.ContextCompat
import com.studymate.ai.R

/**
 * Opens a web link in the user's browser. Failures are swallowed after showing
 * a short localized message, so a device without a browser never crashes.
 */
fun openUrl(context: Context, url: String) {
    val intent = Intent(Intent.ACTION_VIEW, Uri.parse(url))
    runCatching { context.startActivity(intent) }
        .onFailure {
            Toast.makeText(context, context.getString(R.string.error_link), Toast.LENGTH_SHORT)
                .show()
        }
}

/**
 * Opens the system share sheet with [text]. Used by "Send feedback", so the
 * learner can send it with whichever app they already use.
 */
fun shareText(context: Context, subject: String, text: String) {
    val intent = Intent(Intent.ACTION_SEND).apply {
        type = "text/plain"
        putExtra(Intent.EXTRA_SUBJECT, subject)
        putExtra(Intent.EXTRA_TEXT, text)
    }
    val chooser = Intent.createChooser(intent, subject)
    runCatching { context.startActivity(chooser) }
        .onFailure {
            Toast.makeText(context, context.getString(R.string.error_link), Toast.LENGTH_SHORT)
                .show()
        }
}

/** Puts [text] on the clipboard and confirms with a short toast. */
fun copyToClipboard(context: Context, label: String, text: String) {
    val clipboard = ContextCompat.getSystemService(context, ClipboardManager::class.java)
    clipboard?.setPrimaryClip(ClipData.newPlainText(label, text))
    Toast.makeText(context, context.getString(R.string.action_copy) + ": " + label, Toast.LENGTH_SHORT)
        .show()
}
