package com.loglatih.util

import android.content.Context
import android.content.Intent

/** Bagikan teks (misalnya ringkasan sesi) lewat aplikasi apa pun. */
fun shareText(context: Context, text: String) {
    val send = Intent(Intent.ACTION_SEND).apply {
        type = "text/plain"
        putExtra(Intent.EXTRA_TEXT, text)
    }
    context.startActivity(Intent.createChooser(send, "Bagikan ringkasan").addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
}
