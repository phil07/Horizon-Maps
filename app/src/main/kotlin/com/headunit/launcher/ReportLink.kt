package com.headunit.launcher

/**
 * The link that opens GitHub with a report filled in. GitHub refuses one much over 8000 characters ("URI too long"), and that counts the letters
 * as they're written in a link: a line break takes three, an umlaut or a dot in the middle of a line six. So the report is cut by that length,
 * not its own: it was cut at 5000 letters, which a long one could still turn into too many (original's #794).
 */
object ReportLink {
    /** The longest a filled-in report may be in the link; the title and the address come on top. */
    const val MOST = 6500
    private const val SAFE = "abcdefghijklmnopqrstuvwxyzABCDEFGHIJKLMNOPQRSTUVWXYZ0123456789_-!.~'()*"

    /** As much of the start of [text] as takes up to [most] characters in a link, never half of a pair (an emoji). */
    fun fit(text: String, most: Int = MOST): String {
        var used = 0; var i = 0
        while (i < text.length) {
            val cp = text.codePointAt(i)
            used += if (cp < 128) (if (cp.toChar() in SAFE) 1 else 3) else if (cp < 0x800) 6 else if (cp < 0x10000) 9 else 12
            if (used > most) return text.substring(0, i)
            i += Character.charCount(cp)
        }
        return text
    }

    fun url(title: String, body: String): String = "https://github.com/${BuildConfig.UPDATE_REPO}/issues/new?title=" + android.net.Uri.encode(title) + "&body=" + android.net.Uri.encode(fit(body))
}
