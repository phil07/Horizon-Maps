package com.headunit.launcher

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.os.Build
import java.util.Locale

/**
 * Reference passenger-car speed limits and emergency numbers for border-crossing notices.
 * Values are general defaults; posted signs, temporary limits, weather and vehicle-specific rules take precedence.
 * Speed-limit reference: ITF/IRTAD Road Safety Annual Report 2025 (data valid 12 December 2025).
 */
internal data class BorderDrivingInfo(
    val code: String, val country: String, val limits: String, val unit: String, val emergency: String,
    /** What it pays with, and its languages ("" when not listed). */
    val currency: String = "", val languages: String = "",
) {
    private val speed get() = "${say(limits)} $unit".trim()
    /** The emergency number, as shown. */
    val help get() = say(emergency)

    /** One line for the note before the border: "50 / 100 / 130 km/h · Notruf 112 · Euro · Deutsch". */
    fun short(limits: Boolean): String = listOfNotNull(speed.takeIf { limits && unit.isNotEmpty() }, Lang.t("Notruf ", "Emergency ") + help, currency, languages)
        .filter { it.isNotBlank() }.joinToString(" · ")

    /** What's said before the border (a guide: the signs count). */
    fun spoken(limits: Boolean): String {
        val parts = this.limits.replace(Regex(" \\([^)]*\\)"), "").split(" / ").map { say(it).replace("–", Lang.t(" bis ", " to ")) }
        val speeds = if (!limits || unit.isEmpty() || parts.size != 3 || parts[2].none { it.isDigit() } && code != "DE") "" else
            Lang.t("Richtwerte für das Tempo: ${parts[0]} im Ort, ${parts[1]} auf Landstraßen und ${if (code == "DE") "130" else parts[2]} auf Autobahnen. ",
                "Usual limits: ${parts[0]} in towns, ${parts[1]} on country roads and ${if (code == "DE") "130 advised" else parts[2]} on motorways. ")
        return Lang.t("Nächstes Land: $country. ", "Next country: $country. ") + speeds + Lang.t("Notruf ", "Emergency number ") + help.replace(" · ", ", ") + "."
    }

    fun notificationText(): String {
        return listOf(L.t("Typical car limits (urban / rural / motorway): {0}. Emergency: {1}. Follow local signs; limits can vary by road, conditions and vehicle.", speed, help), currency, languages).filter { it.isNotBlank() }.joinToString(" · ")
    }

    /** The limits short enough for one line, "50 / 100 / 130 km/h", or "" when they don't fit in numbers. */
    fun shortLimits(): String {
        val s = limits.replace(Regex("\\s*\\([^)]*\\)"), "").substringBefore(';').replace("up to ", "").replace(" by day", "").replace("no motorways", "–").replace(Regex("\\bnone\\b"), "–").trim()
        return if (unit.isBlank() || s.any { it.isLetter() } || s.none { it.isDigit() }) "" else "$s $unit"
    }

    /** The first emergency number, or "" when it isn't known. */
    fun shortEmergency(): String = Regex("\\d+").find(emergency)?.value.orEmpty()

    companion object {
        /** The words between the figures, in German when the app is. */
        private val WORDS = listOf("none (130 recommended)" to "frei (Richtwert 130)", "up to " to "bis ", "in wet weather" to "bei Nässe", "by day" to "tagsüber", "at night" to "nachts",
            "no motorways" to "keine Autobahnen", "Varies by state and road" to "Je nach Bundesstaat und Straße", "some sections" to "teils", "urban rules changed in 2026" to "innerorts 2026 geändert",
            "in Northern Territory" to "im Northern Territory", "Check posted signs (no verified default in the reference list)" to "Schilder beachten",
            "Not verified in the offline reference list" to "nicht hinterlegt", "police" to "Polizei", "ambulance/fire" to "Rettung und Feuerwehr", "ambulance" to "Rettung", "fire" to "Feuerwehr", " or " to " oder ")
        private fun say(s: String): String = if (!Lang.de) s else WORDS.fold(s) { t, (en, de) -> t.replace(en, de) }

        /** Currency (German, English) and languages (German, English). */
        private class Local(val money: Bilingual, val tongue: Bilingual)
        private fun l(moneyDe: String, moneyEn: String, de: String, en: String) = Local(Bilingual(moneyDe, moneyEn), Bilingual(de, en))
        private val locals = mapOf(
            "AT" to l("Euro", "euro", "Deutsch", "German"), "BE" to l("Euro", "euro", "Niederländisch, Französisch, Deutsch", "Dutch, French, German"),
            "BG" to l("Euro", "euro", "Bulgarisch", "Bulgarian"), "CH" to l("Franken", "francs", "Deutsch, Französisch, Italienisch", "German, French, Italian"),
            "CZ" to l("Kronen", "koruna", "Tschechisch", "Czech"), "DE" to l("Euro", "euro", "Deutsch", "German"), "DK" to l("Kronen", "kroner", "Dänisch", "Danish"),
            "EE" to l("Euro", "euro", "Estnisch", "Estonian"), "ES" to l("Euro", "euro", "Spanisch", "Spanish"), "FI" to l("Euro", "euro", "Finnisch, Schwedisch", "Finnish, Swedish"),
            "FR" to l("Euro", "euro", "Französisch", "French"), "GB" to l("Pfund", "pounds", "Englisch", "English"), "GR" to l("Euro", "euro", "Griechisch", "Greek"),
            "HR" to l("Euro", "euro", "Kroatisch", "Croatian"), "HU" to l("Forint", "forints", "Ungarisch", "Hungarian"), "IE" to l("Euro", "euro", "Englisch, Irisch", "English, Irish"),
            "IT" to l("Euro", "euro", "Italienisch", "Italian"), "LI" to l("Franken", "francs", "Deutsch", "German"), "LT" to l("Euro", "euro", "Litauisch", "Lithuanian"),
            "LU" to l("Euro", "euro", "Luxemburgisch, Französisch, Deutsch", "Luxembourgish, French, German"), "LV" to l("Euro", "euro", "Lettisch", "Latvian"),
            "NL" to l("Euro", "euro", "Niederländisch", "Dutch"), "NO" to l("Kronen", "kroner", "Norwegisch", "Norwegian"), "PL" to l("Zloty", "zloty", "Polnisch", "Polish"),
            "PT" to l("Euro", "euro", "Portugiesisch", "Portuguese"), "RO" to l("Leu", "lei", "Rumänisch", "Romanian"), "SE" to l("Kronen", "kronor", "Schwedisch", "Swedish"),
            "SI" to l("Euro", "euro", "Slowenisch", "Slovenian"), "SK" to l("Euro", "euro", "Slowakisch", "Slovak"), "TR" to l("Lira", "lira", "Türkisch", "Turkish"),
        )

        private data class Rule(val limits: String, val unit: String = "km/h", val emergency: String = "112")
        private val rules = mapOf(
            "NO" to Rule("50 / 80 / 90–110", emergency = "112 police · 113 ambulance · 110 fire"),
            "SE" to Rule("50 / 60–100 / 110–120"),
            "DK" to Rule("50 / 80 / 110–130"),
            "FI" to Rule("30–60 / 80–100 / 100–120"),
            "IS" to Rule("50 / 80–90 / no motorways"),
            "GB" to Rule("30 / 60 / 70", "mph", "999 or 112"),
            "IE" to Rule("up to 60 / 60–100 / 120", emergency = "112 or 999"),
            "FR" to Rule("50 / 80–90 / 130 (110 in wet weather)"),
            "DE" to Rule("50 / 100 / none (130 recommended)", emergency = "112 ambulance/fire · 110 police"),
            "NL" to Rule("30–50 / 60–80 / 100 by day; 100–130 at night"),
            "BE" to Rule("30–50 / 70–90 / 120"),
            "LU" to Rule("50 / 90 / 130 (110 in wet weather)"),
            "ES" to Rule("20–50 / 90 / 120"),
            "PT" to Rule("50 / 90 / 120"),
            "IT" to Rule("50 / 70–90 / 130"),
            "AT" to Rule("50 / 100 / 130"),
            "CH" to Rule("50 / 80 / 120"),
            "PL" to Rule("50 / 90–100 / 140"),
            "CZ" to Rule("50 / 90 / 130"),
            "SK" to Rule("50 / 90 / 130"),
            "SI" to Rule("50 / 90 / 130"),
            "HR" to Rule("50 / 90 / 130"),
            "HU" to Rule("50 / 90 / 130"),
            "RO" to Rule("50 / 90 / 130"),
            "BG" to Rule("50 / 90 / 140"),
            "GR" to Rule("30–50 / 90 / 130 (urban rules changed in 2026)"),
            "EE" to Rule("50 / 90 / 110–120"),
            "LV" to Rule("50 / 90 / 120"),
            "LT" to Rule("50 / 90 / 130"),
            "CY" to Rule("50 / 80 / 100"),
            "MT" to Rule("50 / 80 / no motorways"),
            "TR" to Rule("50 / 90 / 120"),
            "US" to Rule("Varies by state and road", "mph", "911"),
            "CA" to Rule("40–70 / 80–90 / 100–110", "km/h", "911"),
            "AU" to Rule("50 / 100–110 / 100–110 (up to 130 in Northern Territory)", "km/h", "000"),
            "NZ" to Rule("50 / 100 / 100 (some sections 110–120)", "km/h", "111"),
        )

        fun forCountry(code: String): BorderDrivingInfo? {
            val cc = code.trim().uppercase()
            if (cc !in Locale.getISOCountries()) return null
            val country = Countries.name(cc)
            val rule = rules[cc]
            val other112 = setOf("AL", "AD", "BA", "LI", "MD", "ME", "MK", "NO", "RS", "CH", "TR")
            return BorderDrivingInfo(
                code = cc, country = country,
                limits = rule?.limits ?: "Check posted signs (no verified default in the reference list)",
                unit = rule?.unit.orEmpty(),
                emergency = rule?.emergency ?: if (cc in other112) "112" else "Not verified in the offline reference list",
                currency = locals[cc]?.money?.s.orEmpty(), languages = locals[cc]?.tongue?.s.orEmpty(),
            )
        }
    }
}

/** A separate, auto-cancelling notification so the ongoing navigation notification is never replaced. */
internal object BorderCrossingNotifier {
    private const val CHANNEL = "border_crossings"
    private const val ID = 389

    fun show(ctx: Context, info: BorderDrivingInfo) {
        try {
            val manager = ctx.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
            if (Build.VERSION.SDK_INT >= 26 && manager.getNotificationChannel(CHANNEL) == null) {
                manager.createNotificationChannel(NotificationChannel(CHANNEL, Lang.t("Länderwechsel", "Country changes"), NotificationManager.IMPORTANCE_DEFAULT).apply {
                    description = Lang.t("Tempolimits und Notruf, wenn du in ein anderes Land fährst", "Speed limits and emergency number when you enter another country")
                    setShowBadge(false)
                })
            }
            val intent = Intent(ctx, MainActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_REORDER_TO_FRONT)
            val pending = PendingIntent.getActivity(ctx, ID, intent, PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE)
            val body = info.notificationText()
            val builder = if (Build.VERSION.SDK_INT >= 26) Notification.Builder(ctx, CHANNEL) else {
                @Suppress("DEPRECATION")
                Notification.Builder(ctx)
            }
            val notification = builder.setSmallIcon(R.drawable.ic_stat_nav)
                .setContentTitle(L.t("Entering {0}", info.country))
                .setContentText(info.short(limits = true))
                .setStyle(Notification.BigTextStyle().bigText(body))
                .setContentIntent(pending)
                .setCategory(Notification.CATEGORY_NAVIGATION)
                .setAutoCancel(true)
                .setOnlyAlertOnce(true)
                .build()
            manager.notify(ID, notification)
        } catch (_: SecurityException) {
            // Notifications may be disabled by the user or denied by Android 13's runtime permission.
        } catch (_: Exception) { }
    }
}
