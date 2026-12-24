package com.headunit.launcher

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.net.Uri

/**
 * Hands a destination to A Better Routeplanner (ABRP). Its links can only open a saved plan or a charger (abetterrouteplanner.com/resources/api),
 * not a destination, so its app gets the place as a map link or shared text when it takes one. Otherwise ABRP opens and the place is ready to
 * paste. The battery level can't be handed over, so it is shown to type in.
 */
internal object Abrp {
    private const val APP = "com.iternio.abrpapp"

    fun open(n: NavEngine, p: Place) {
        val ctx = n.ctx
        val at = String.format(java.util.Locale.US, "%.6f,%.6f", p.pos.lat, p.pos.lon)
        val pct = if (n.isEv) n.evNowPct() else null
        val battery = pct?.let { Lang.t(" Akku jetzt: $it %.", " Battery now: $it%.") }.orEmpty()
        val takes = listOf(
            Intent(Intent.ACTION_VIEW, Uri.parse("geo:$at?q=$at(" + Uri.encode(p.name) + ")")),
            Intent(Intent.ACTION_SEND).setType("text/plain").putExtra(Intent.EXTRA_TEXT, "https://www.google.com/maps/search/?api=1&query=$at"),
        ).map { it.setPackage(APP) }.firstOrNull { it.resolveActivity(ctx.packageManager) != null }
        if (takes != null && start(ctx, takes)) { n.toast(Lang.t("Ziel an ABRP übergeben.", "Destination handed to ABRP.") + battery, 5000); return }
        // (its search takes coordinates as well as names)
        try { ctx.getSystemService(ClipboardManager::class.java).setPrimaryClip(ClipData.newPlainText("ABRP", at)) } catch (e: Exception) { softFail(e) }
        val app = ctx.packageManager.getLaunchIntentForPackage(APP)
        if ((app != null && start(ctx, app)) || start(ctx, Intent(Intent.ACTION_VIEW, Uri.parse("https://abetterrouteplanner.com/"))))
            n.toast(Lang.t("Ziel kopiert: In ABRP in die Suche einfügen.", "Destination copied: paste it into ABRP's search.") + battery, 7000)
        else n.toast(Lang.t("ABRP lässt sich nicht öffnen", "ABRP can't be opened"), 3500)
    }

    private fun start(ctx: Context, i: Intent): Boolean = try { ctx.startActivity(i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)); true } catch (e: Exception) { false }
}
