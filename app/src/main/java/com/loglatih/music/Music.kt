package com.loglatih.music

import android.content.Context
import android.content.Intent
import android.media.AudioManager
import android.net.Uri
import android.view.KeyEvent
import com.loglatih.model.AppSettings

/**
 * Tautan ke aplikasi musik APA PUN. Bukan login ke satu layanan:
 * - membuka aplikasi musik pilihan atau tautan playlist (aplikasi yang menangani tautan itu akan terbuka),
 * - mengendalikan pemutaran (putar/jeda, lanjut, sebelumnya) lewat tombol media sistem,
 *   sehingga bekerja untuk aplikasi musik apa pun yang sedang memutar.
 */
object Music {
    data class App(val label: String, val pkg: String)

    val known = listOf(
        App("Spotify", "com.spotify.music"),
        App("YouTube Music", "com.google.android.apps.youtube.music"),
        App("Apple Music", "com.apple.android.music"),
        App("Amazon Music", "com.amazon.mp3"),
        App("Deezer", "deezer.android.app"),
        App("SoundCloud", "com.soundcloud.android"),
        App("JOOX", "com.tencent.ibg.joox"),
        App("Resso", "com.moonvideo.android.resso")
    )

    /** Aplikasi musik dari daftar di atas yang terpasang di perangkat ini. */
    fun installed(context: Context): List<App> =
        known.filter { context.packageManager.getLaunchIntentForPackage(it.pkg) != null }

    /** Buka tautan playlist (jika ada) atau aplikasi musik yang dipilih. Mengembalikan false bila gagal. */
    fun open(context: Context, settings: AppSettings): Boolean {
        val url = settings.playlistUrl.trim()
        val pkg = settings.musicApp
        if (url.isNotEmpty()) {
            val uri = Uri.parse(if (url.contains("://")) url else "https://$url")
            val base = Intent(Intent.ACTION_VIEW, uri).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            if (pkg.isNotEmpty()) {
                try {
                    context.startActivity(Intent(base).setPackage(pkg))
                    return true
                } catch (e: Exception) {
                    // lanjut ke pemilihan aplikasi sistem
                }
            }
            return try {
                context.startActivity(base)
                true
            } catch (e: Exception) {
                false
            }
        }
        if (pkg.isNotEmpty()) {
            val launch = context.packageManager.getLaunchIntentForPackage(pkg) ?: return false
            return try {
                context.startActivity(launch.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
                true
            } catch (e: Exception) {
                false
            }
        }
        return false
    }

    /** Kirim tombol media ke aplikasi musik yang sedang aktif. */
    fun control(context: Context, keyCode: Int) {
        val audio = context.getSystemService(Context.AUDIO_SERVICE) as AudioManager
        audio.dispatchMediaKeyEvent(KeyEvent(KeyEvent.ACTION_DOWN, keyCode))
        audio.dispatchMediaKeyEvent(KeyEvent(KeyEvent.ACTION_UP, keyCode))
    }
}
