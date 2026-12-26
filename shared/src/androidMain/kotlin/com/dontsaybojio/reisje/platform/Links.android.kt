package com.dontsaybojio.reisje.platform

import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.net.Uri

class AndroidLinkOpener(context: Context) : LinkOpener {
    private val context = context.applicationContext

    override fun open(url: String, onFailed: () -> Unit) {
        val uri = Uri.parse(url)
        // SENDTO: email apps only, not everything that can "view" something.
        val action = if (uri.scheme == "mailto") Intent.ACTION_SENDTO else Intent.ACTION_VIEW
        try {
            context.startActivity(Intent(action, uri).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
        } catch (_: ActivityNotFoundException) {
            onFailed()
        }
    }
}
