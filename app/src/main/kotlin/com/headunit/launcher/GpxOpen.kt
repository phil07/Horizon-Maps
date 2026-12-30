package com.headunit.launcher

import android.content.Context
import android.content.Intent
import android.net.Uri

/** A .gpx file opened with the app, or shared to it, from a messenger, the file manager or an e-mail (the original's #824). */
internal object GpxOpen {
    /** The file in [i], or null when it's something else (a link, an address). */
    fun fileIn(i: Intent?): Uri? = when (i?.action) {
        Intent.ACTION_VIEW -> i.data?.takeIf { it.scheme == "content" || it.scheme == "file" }
        @Suppress("DEPRECATION") Intent.ACTION_SEND -> i.getParcelableExtra(Intent.EXTRA_STREAM) as? Uri
        else -> null
    }

    /** What came of it: the track's [id] (one you already have is taken again, not kept twice), or [why] it couldn't be read. Off the main thread. */
    fun take(c: Context, file: Uri): GpxStore.Added { GpxStore.tracksNow(c); return GpxStore.add(c, file, once = true) }
}
