package com.headunit.launcher.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.headunit.launcher.BrandChoice
import com.headunit.launcher.ChargeOperators
import com.headunit.launcher.ChargePrices
import com.headunit.launcher.ChargerInfo
import com.headunit.launcher.EvTrip
import com.headunit.launcher.Geo
import com.headunit.launcher.FuelBrands
import com.headunit.launcher.Lang
import com.headunit.launcher.NavEngine
import com.headunit.launcher.PreferenceKeys
import com.headunit.launcher.Prefs
import com.headunit.launcher.Route
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

private fun stopsText(count: Int, minutes: Int) =
    if (count == 1) Lang.t("1 Ladestopp · $minutes Min. laden", "1 charging stop · $minutes min charging")
    else Lang.t("$count Ladestopps · $minutes Min. laden", "$count charging stops · $minutes min charging")

private fun costText(euros: Double?) = euros?.let { " · ≈ " + ChargePrices.money(it) }.orEmpty()

/** On a route's card: the charging it needs (its time and arrival count it), or that it's still being planned. */
@Composable
internal fun ChargingLine(engine: NavEngine, r: Route) {
    val charge = engine.charge
    if (!charge.on) return
    val planned = charge.planned
    val plan = if (planned.isEmpty()) charge.planFor(r) else null
    val (text, color) = when {
        planned.isNotEmpty() -> stopsText(planned.size, planned.sumOf { it.minutes }) + costText(charge.cost(planned)) to Good
        plan?.short != null -> Lang.t("Akku reicht nicht", "Battery falls short") to Bad
        plan == null -> if (charge.pending) Lang.t("Ladestopps werden geplant …", "Planning the charging …") to LocalVw.current.sub else return
        plan.stops.isEmpty() -> return
        else -> stopsText(plan.stops.size, plan.minutes) + costText(charge.cost(plan.stops)) to Good
    }
    Text(text, color = color, fontSize = 13.sp, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
}

/** Another charger in words: "+4 Min. · 300 kW · 6 von 8 frei · 0,59 €/kWh · laden auf 62 % (14 Min.)". */
internal fun otherText(engine: NavEngine, o: EvTrip.Other): String = listOfNotNull(
    when { o.moreMin > 0 -> "+${o.moreMin} min"; o.moreMin < 0 -> "−${-o.moreMin} min"; else -> Lang.t("gleich schnell", "as quick") },
    o.stop.n.kw?.let { "$it kW" }, o.free?.let { (f, t) -> Lang.t("$f von $t frei", "$f of $t free") } ?: o.stop.n.points?.let { if (it == 1) Lang.t("1 Ladepunkt", "1 charge point") else Lang.t("$it Ladepunkte", "$it charge points") },
    ChargePrices.known(engine.prefs, o.stop.n)?.let { ChargePrices.perKwh(it) }, Lang.t("laden auf ${o.stop.toPct} % (${o.stop.minutes} Min.)", "charge to ${o.stop.toPct}% (${o.stop.minutes} min)")).joinToString(" · ")

/** Under the route options: the charging stops of the chosen route, with the charge on arrival and how long each takes, and a warning when they don't get you there. */
@Composable
internal fun ChargingPlanRow(engine: NavEngine) {
    val charge = engine.charge
    val r = engine.route
    if (!charge.on || r == null) return
    val plan = charge.planFor(r)
    val stops = charge.planned.ifEmpty { plan?.stops.orEmpty() }
    val short = plan?.short
    if (stops.isEmpty() && short == null) return
    val c = LocalVw.current
    // the stop that was tapped: other chargers for it
    var open by remember(r, stops) { mutableStateOf<com.headunit.launcher.EvStop?>(null) }
    var others by remember(r, stops) { mutableStateOf<List<EvTrip.Other>?>(null) }
    androidx.compose.runtime.LaunchedEffect(open) { others = null; open?.let { others = charge.others(it) } }
    Column(Modifier.floating(24.dp).padding(horizontal = 16.dp, vertical = 8.dp).widthIn(max = 460.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
        // (a long list scrolls by itself, so the routes and Start stay in view)
        Column(Modifier.heightIn(max = if (open == null) 96.dp else 240.dp).verticalScroll(rememberScrollState())) {
            stops.forEachIndexed { i, s ->
                // the network first (unless the name already says it), with a star for one of the preferred ones
                val op = ChargeOperators.label(s.n)?.takeUnless { s.n.place.name.contains(it, ignoreCase = true) }
                Text(listOfNotNull("${i + 1}. " + (if (s.fixed) "✓ " else "") + (if (s.preferred) "★ " else "") + s.n.place.name, op, Geo.fmtDist(s.n.dist, engine.imperial), s.n.kw?.let { "$it kW" },
                    Lang.t("Ankunft ${s.arrPct} %, laden auf ${s.toPct} % (${s.minutes} Min.)", "arrive ${s.arrPct}%, charge to ${s.toPct}% (${s.minutes} min)"),
                    charge.cost(s)?.let { e -> "≈ " + ChargePrices.money(e) + (ChargePrices.known(engine.prefs, s.n)?.let { p -> " (" + ChargePrices.perKwh(p) + ")" } ?: "") }).joinToString(" · "),
                    color = c.text, fontSize = 13.sp, maxLines = 2, overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.fillMaxWidth().clickable(onClickLabel = Lang.t("Andere Ladesäule wählen", "Choose another charger")) { open = if (open === s) null else s }.padding(vertical = 4.dp))
                com.headunit.launcher.AroundCharger.text(s.n.place.pos).takeIf { it.isNotEmpty() }?.let { Text(it, color = c.sub, fontSize = 12.sp, maxLines = 2, overflow = TextOverflow.Ellipsis, modifier = Modifier.padding(start = 14.dp)) }
                if (open === s) {
                    SButton(Lang.t("An die Auto-App senden", "Send to the car's app")) { com.headunit.launcher.CarApp.send(engine.ctx, s.n.place) }
                    val l = others
                    if (l == null) Text(Lang.t("Suche andere Ladesäulen …", "Looking for other chargers …"), color = c.sub, fontSize = 13.sp, modifier = Modifier.padding(start = 14.dp, bottom = 4.dp))
                    else if (l.isEmpty()) Text(Lang.t("Keine andere passende Ladesäule gefunden", "No other charger fits here"), color = c.sub, fontSize = 13.sp, modifier = Modifier.padding(start = 14.dp, bottom = 4.dp))
                    else for (o in l) Column(Modifier.fillMaxWidth().clickable { open = null; charge.choose(o) }.padding(start = 14.dp, top = 6.dp, bottom = 6.dp)) {
                        Text(o.stop.n.place.name, color = c.accent, fontSize = 14.sp, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        Text(otherText(engine, o), color = c.sub, fontSize = 13.sp, maxLines = 2, overflow = TextOverflow.Ellipsis)
                        com.headunit.launcher.AroundCharger.text(o.stop.n.place.pos).takeIf { it.isNotEmpty() }?.let { Text(it, color = c.sub, fontSize = 12.sp, maxLines = 2, overflow = TextOverflow.Ellipsis) }
                    }
                }
            }
            if (open == null) Text(Lang.t("Tippe auf einen Ladestopp, um ihn zu tauschen", "Tap a charging stop to change it"), color = c.sub, fontSize = 12.sp)
        }
        charge.slowerTip(r)?.let { t ->
            val speed = if (engine.imperial) "${Math.round(t.kmh / 1.609344)} mph" else "${t.kmh} km/h"
            val time = if (t.moreMin > 0) Lang.t("${t.moreMin} Min. länger", "${t.moreMin} min longer") else if (t.moreMin < 0) Lang.t("sogar ${-t.moreMin} Min. schneller", "even ${-t.moreMin} min quicker") else Lang.t("gleich schnell", "just as quick")
            Text(if (t.stops == 1) Lang.t("Mit höchstens $speed sparst du einen Ladestopp ($time)", "At $speed at most you save a charging stop ($time)")
                else Lang.t("Mit höchstens $speed sparst du ${t.stops} Ladestopps ($time)", "At $speed at most you save ${t.stops} charging stops ($time)"), color = Good, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
        }
        if (short != null) Text(charge.warning(short), color = Bad, fontSize = 13.sp, fontWeight = FontWeight.Bold)
    }
}

/** Settings › Fuel › Your electric car: the charge points on the map (ChargerMap.kt). */
@Composable
internal fun ChargersOnMapItems(prefs: Prefs) {
    SToggle(prefs, Lang.t("Ladesäulen auf der Karte", "Chargers on the map"), PreferenceKeys.CHARGERS_ON_MAP, true,
        Lang.t("Mit Leistung und, wo bekannt, freien Ladepunkten. Grün: etwas frei, rot: alles belegt oder außer Betrieb, blau: unbekannt",
            "With their power and, where known, how many are free. Green: some free, red: all in use or out of order, blue: not known"))
    if (prefs.b(PreferenceKeys.CHARGERS_ON_MAP, true))
        SToggle(prefs, Lang.t("Ladesäulen in Frankreich, den Niederlanden, Brüssel und der Schweiz", "Chargers in France, the Netherlands, Brussels and Switzerland"), PreferenceKeys.CHARGERS_ABROAD, false,
            Lang.t("Braucht viele Daten, sobald die Karte dort ist: Frankreich etwa 130 MB im Monat und 10 MB alle 10 Minuten, Niederlande 5 MB alle 20 Minuten, Schweiz 1 MB alle 3 Tage",
                "Uses a lot of data while the map is there: France about 130 MB a month and 10 MB every 10 minutes, the Netherlands 5 MB every 20 minutes, Switzerland 1 MB every 3 days"))
}

/** Settings › Fuel › Your electric car: how the charging stops are planned, and where the chargers come from. */
@Composable
internal fun ChargingPlanItems(prefs: Prefs, imperial: Boolean) {
    SToggle(prefs, Lang.t("Ladestopps planen", "Plan charging stops"), PreferenceKeys.SMARTFUEL, true,
        Lang.t("Plant für jede Route die nötigen Ladestopps, rechnet die Ladezeit mit ein und plant unterwegs neu, wenn der Akku anders reicht als gedacht",
            "Plans the charging stops each route needs, counts the charging time, and plans again on the way when the battery lasts differently from what was expected"))
    if (!prefs.b(PreferenceKeys.SMARTFUEL, true)) { OpenChargeMapItem(prefs); return }
    SToggle(prefs, Lang.t("Wenige Ladestopps", "Few charging stops"), PreferenceKeys.EV_FEWEST, false,
        Lang.t("Aus: die schnellste Ankunft, oft mit kürzeren Stopps. An: so wenige Stopps wie möglich, dafür längere", "Off: the quickest arrival, often with shorter stops. On: as few stops as possible, but longer ones"))
    SToggle(prefs, Lang.t("Volle Ladestopps meiden", "Avoid full charging stops"), PreferenceKeys.EV_AVOID_FULL, true,
        Lang.t("Kurz vor dem Stopp prüfen, ob etwas frei ist, und sonst neu planen. Klappt nur, wo die Säulen es melden", "Checks shortly before a stop whether anything is free, and plans again if not. Only works where the chargers say so"))
    SToggle(prefs, Lang.t("Melden, wenn genug geladen ist", "Tell me when it's charged enough"), PreferenceKeys.EV_DONE_NOTE, true,
        Lang.t("Und kurz bevor eine Blockiergebühr beginnt, wenn sie bekannt ist", "And shortly before a blocking fee starts, where it's known"))
    fun distances(vararg km: Int) = km.map { it.toString() to Geo.fmtDist(it * 1000.0, imperial) }
    fun choice(key: String, usual: Int) = prefs.i(key, usual).toString()
    fun pick(key: String): (String) -> Unit = { v -> v.toIntOrNull()?.let { prefs.put(key, it) } }
    SChoice(Lang.t("Reserve am Ziel", "Left at the destination"), distances(10, 30, 50, 100, 150), choice(PreferenceKeys.EV_DEST_KM, EvTrip.DEST_KM),
        Lang.t("So viel Reichweite soll bei der Ankunft übrig sein", "The range to have left when you arrive"), onPick = pick(PreferenceKeys.EV_DEST_KM))
    SChoice(Lang.t("Reserve am Ladestopp", "Left at each charger"), distances(10, 20, 30, 50, 80), choice(PreferenceKeys.EV_CHARGER_KM, EvTrip.CHARGER_KM),
        Lang.t("So viel Reichweite soll an jeder Ladesäule noch übrig sein", "The range to have left when you get to a charger"), onPick = pick(PreferenceKeys.EV_CHARGER_KM))
    if (ChargeOperators.selected(prefs).isNotEmpty() || ChargeOperators.typed(prefs).isNotEmpty())
        SChoice(Lang.t("Mehrzeit für meine Anbieter", "Extra time for my networks"), listOf(0, 5, 10, 20, 30).map { it.toString() to "$it min" }, choice(PreferenceKeys.EV_PREF_MIN, EvTrip.PREF_MIN),
            Lang.t("So viel länger darf die Fahrt dafür höchstens dauern", "How much longer the trip may take for them at most"), onPick = pick(PreferenceKeys.EV_PREF_MIN))
    OpenChargeMapItem(prefs)
}

/** Settings › Fuel & charging: what a kWh costs at the chargers. */
@Composable
internal fun ChargePriceItems(prefs: Prefs) {
    SToggle(prefs, Lang.t("Ladepreise anzeigen", "Show charging prices"), PreferenceKeys.EV_PRICES_ONLINE, true,
        Lang.t("Preise fürs Laden ohne Vertrag in Deutschland (MobiData BW), den Niederlanden (NDW) und der Schweiz (Bundesamt für Energie, zum Tageskurs in Euro). Nicht jede Säule meldet einen", "Prices for charging without a contract in Germany (MobiData BW), the Netherlands (NDW) and Switzerland (Federal Office of Energy, in euros at the day's rate). Not every charger publishes one"))
    val ph = Lang.t("z. B. 0,59", "e.g. 0.59")
    SFieldItem(Lang.t("Mein Preis am Schnelllader (€ je kWh)", "My price at fast chargers (€ per kWh)"), prefs.s(PreferenceKeys.EV_PRICE_DC, ""),
        Lang.t("Ab 50 kW, wenn die Säule keinen Preis meldet", "From 50 kW, when the charger publishes no price"), placeholder = ph, number = true) { prefs.put(PreferenceKeys.EV_PRICE_DC, it.trim().take(6)) }
    SFieldItem(Lang.t("Mein Preis an normalen Säulen (€ je kWh)", "My price at normal chargers (€ per kWh)"), prefs.s(PreferenceKeys.EV_PRICE_AC, ""),
        placeholder = ph, number = true) { prefs.put(PreferenceKeys.EV_PRICE_AC, it.trim().take(6)) }
    SFieldItem(Lang.t("Meine Preise je Anbieter", "My prices by network"), prefs.s(PreferenceKeys.EV_PRICE_NETS, ""),
        Lang.t("Für Ladekarten und Abos, mit Strichpunkt getrennt. Sie gelten vor dem gemeldeten Preis", "For charging cards and subscriptions, separated by semicolons. They count before the published price"),
        placeholder = Lang.t("EnBW 0,39; Ionity 0,49", "EnBW 0.39; Ionity 0.49")) { prefs.put(PreferenceKeys.EV_PRICE_NETS, it.take(300)) }
    if (prefs.b(PreferenceKeys.SMARTFUEL, true)) SToggle(prefs, Lang.t("Günstige Ladestopps bevorzugen", "Prefer cheaper charging stops"), PreferenceKeys.EV_CHEAP, false,
        Lang.t("Nur wenn es kaum länger dauert und kein Stopp dazukommt", "Only when it hardly takes longer and adds no stop"))
}

/** The driver's charging networks: the one list for the planner, the lists and the map, and whether others are shown at all. */
@Composable
internal fun NetworksItems(prefs: Prefs) {
    BrandsItem(prefs, ChargeOperators, Lang.t("Meine Ladeanbieter", "My charging networks"), Lang.t("Ladestopps nehmen sie, wenn es kaum länger dauert", "Charging stops use them when it hardly takes longer"))
    SFieldItem(Lang.t("Weitere Anbieter", "Other networks"), prefs.s(PreferenceKeys.EV_PROVIDERS, ""), Lang.t("Fehlt einer in der Liste? Namen mit Komma trennen", "One missing from the list? Separate names with commas"),
        placeholder = Lang.t("z. B. Stadtwerke Kiel", "e.g. Osprey, Gridserve")) {
        // (the switch is written with it: names without one are the former filter field's, see SettingsMigration)
        prefs.put(PreferenceKeys.EV_PROVIDERS_ONLY, prefs.b(PreferenceKeys.EV_PROVIDERS_ONLY, false)); prefs.put(PreferenceKeys.EV_PROVIDERS, it.take(120))
    }
    if (ChargeOperators.selected(prefs).isNotEmpty() || ChargeOperators.typed(prefs).isNotEmpty())
        SToggle(prefs, Lang.t("Nur meine Ladeanbieter zeigen", "Only show my networks"), PreferenceKeys.EV_PROVIDERS_ONLY, false,
            Lang.t("Andere Ladesäulen fehlen dann auf der Karte, in den Listen und bei den Ladestopps", "Other chargers are then left off the map, the lists and the charging stops"))
}

/** The petrol station brands to prefer, or the only ones to show. */
@Composable
internal fun FuelBrandItems(prefs: Prefs) {
    BrandsItem(prefs, FuelBrands, Lang.t("Meine Tankstellenmarken", "My station brands"), Lang.t("Sie stehen in den Listen zuerst und werden beim Tankvorschlag bevorzugt. Ob eine Tankkarte dort gilt, weiß die App nicht", "They come first in the lists and are preferred for the suggested fuel stop. The app can't tell whether a fuel card is taken there"))
    SFieldItem(Lang.t("Weitere Marken", "Other brands"), prefs.s(PreferenceKeys.FUEL_BRANDS_MORE, ""), Lang.t("Fehlt eine in der Liste? Namen mit Komma trennen", "One missing from the list? Separate names with commas"),
        placeholder = Lang.t("z. B. Oil!, Score", "e.g. Applegreen, Gulf")) { prefs.put(PreferenceKeys.FUEL_BRANDS_MORE, it.take(120)) }
    if (FuelBrands.any(prefs)) SToggle(prefs, Lang.t("Nur meine Marken zeigen", "Only show my brands"), PreferenceKeys.FUEL_BRANDS_ONLY, false,
        Lang.t("Andere Tankstellen fehlen dann auf der Karte, in den Listen und beim Tankvorschlag. „Alle“ in der Liste zeigt sie vorübergehend", "Other stations are then left off the map, the lists and the suggested fuel stop. \"All\" in the list shows them for now"))
}

/** A choice of brands, ticked in a drop-down list that stays open, so several can be picked in one go. */
@Composable
private fun BrandsItem(prefs: Prefs, brands: BrandChoice, title: String, hint: String) {
    val c = LocalVw.current
    var open by remember { mutableStateOf(false) }
    val sel = brands.selected(prefs)
    val names = brands.all.filter { it.id in sel }.map { it.label }
    val chosen = when {
        names.isEmpty() -> Lang.t("Noch keine ausgewählt", "None chosen yet")
        names.size <= 4 -> names.joinToString(", ")
        else -> names.take(3).joinToString(", ") + " + ${names.size - 3}"
    }
    SItem(title, "$chosen. $hint", onClick = { open = true }) {
        SButton(if (names.isEmpty()) Lang.t("Auswählen", "Choose") else Lang.t("Ändern", "Change")) { open = true }
        // limited height and scrolling: the car's screen is short
        DropdownMenu(open, { open = false }, Modifier.heightIn(max = 360.dp).widthIn(min = 260.dp), containerColor = c.panel) {
            if (sel.isNotEmpty()) DropdownMenuItem({ Text(Lang.t("Alle abwählen", "Clear all"), color = c.accent, fontSize = 15.sp, fontWeight = FontWeight.SemiBold) },
                onClick = { brands.setSelected(prefs, emptySet()) })
            for (o in brands.all) {
                val toggle = { brands.setSelected(prefs, if (o.id in sel) sel - o.id else sel + o.id) }
                DropdownMenuItem({ Text(o.label, color = c.text, fontSize = 15.sp) }, onClick = toggle, leadingIcon = {
                    Checkbox(o.id in sel, { toggle() }, colors = CheckboxDefaults.colors(checkedColor = c.accent, uncheckedColor = c.sub, checkmarkColor = onAccent()))
                })
            }
        }
    }
}

/** The own key for Open Charge Map, with a test, and where the planner's chargers come from (both registers ask to be named). */
@Composable
private fun OpenChargeMapItem(prefs: Prefs) {
    val scope = rememberCoroutineScope()
    var result by remember { mutableStateOf("") }
    SFieldItem(Lang.t("Open-Charge-Map-Schlüssel", "Open Charge Map key"), prefs.s(PreferenceKeys.OCM_KEY, ""),
        Lang.t("Freiwillig: mehr Ladesäulen mit Leistung, auch außerhalb Deutschlands. Kostenlos auf openchargemap.org", "Optional: more chargers with their power, outside Germany too. Free at openchargemap.org"),
        placeholder = Lang.t("Schlüssel einfügen", "Paste the key"), password = true) { prefs.put(PreferenceKeys.OCM_KEY, it.trim()); result = "" }
    SItem(Lang.t("Quellen der Ladesäulen", "Where the chargers come from"),
        result.ifBlank { Lang.t("TomTom, OpenStreetMap, Ladesäulenregister der Bundesnetzagentur (Bundesnetzagentur.de, CC BY 4.0), Open Charge Map (CC BY-SA 4.0), MobiData BW, transport.data.gouv.fr (Licence Ouverte 2.0), NDW (CC0), Brussels Mobility (CC BY 4.0), Bundesamt für Energie BFE (ich-tanke-strom.ch)",
            "TomTom, OpenStreetMap, Germany's charger register (Bundesnetzagentur.de, CC BY 4.0), Open Charge Map (CC BY-SA 4.0), MobiData BW, transport.data.gouv.fr (Licence Ouverte 2.0), NDW (CC0), Brussels Mobility (CC BY 4.0), Swiss Federal Office of Energy (ich-tanke-strom.ch)") }) {
        if (prefs.s(PreferenceKeys.OCM_KEY, "").isNotBlank()) SButton(Lang.t("Schlüssel testen", "Test key")) {
            result = Lang.t("Wird geprüft …", "Checking …")
            scope.launch { result = withContext(Dispatchers.IO) { com.headunit.launcher.KeyTest.of(PreferenceKeys.OCM_KEY, prefs)?.note.orEmpty() } }
        }
    }
}
