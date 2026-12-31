package com.headunit.launcher

/**
 * The common fast-charging networks in Germany and around it, for "preferred operators" (Settings > Fuel > Your electric car).
 * A charger's operator comes as a company name ("EnBW mobility+ AG und Co.KG", "Tesla Germany GmbH") from TomTom, OpenStreetMap
 * or the Bundesnetzagentur register, and its name often carries the brand too ("IONITY Aichstetten"), so both are searched.
 */
internal object ChargeOperators : BrandChoice(listOf(
    Brand("ionity", "IONITY", listOf("ionity")),
    Brand("enbw", "EnBW", listOf("enbw")),
    Brand("tesla", "Tesla Supercharger", listOf("tesla", "supercharger")),
    Brand("aral", "Aral pulse", listOf("aral")),
    Brand("bp", "BP pulse", listOf("bp", "bp pulse")),
    Brand("shell", "Shell Recharge", listOf("shell", "newmotion")),
    Brand("ewe", "EWE Go", listOf("ewe go", "ewe")),
    Brand("allego", "Allego", listOf("allego")),
    Brand("fastned", "Fastned", listOf("fastned")),
    Brand("eon", "E.ON Drive", listOf("e.on", "eon drive", "e-on")),
    Brand("mer", "Mer", listOf("mer", "mer germany")),
    Brand("total", "TotalEnergies", listOf("totalenergies", "total")),
    Brand("electra", "Electra", listOf("electra")),
    Brand("atlante", "Atlante", listOf("atlante")),
    Brand("pfalzwerke", "Pfalzwerke", listOf("pfalzwerke")),
    Brand("vattenfall", "Vattenfall InCharge", listOf("vattenfall", "incharge")),
    Brand("elli", "Elli / Volkswagen", listOf("elli", "volkswagen group charging", "volkswagen charging")),
    Brand("mercedes", "Mercedes-Benz HPC", listOf("mercedes-benz hpc", "mercedes-benz charging", "mercedes hpc", "mercedes-benz high-power")),
    Brand("porsche", "Porsche", listOf("porsche")),
    Brand("lidl", "Lidl", listOf("lidl")),
    Brand("kaufland", "Kaufland", listOf("kaufland")),
    Brand("aldi", "ALDI", listOf("aldi")),
    Brand("eam", "EAM", listOf("eam")),
    Brand("comfortcharge", "Comfortcharge", listOf("comfortcharge", "comfort charge")),
    Brand("maingau", "Maingau", listOf("maingau")),
    Brand("ladenetz", "Ladenetz", listOf("ladenetz")),
    Brand("stadtwerke", "Stadtwerke", listOf("stadtwerke")),
), PreferenceKeys.EV_PREF_OPS, PreferenceKeys.EV_PROVIDERS, PreferenceKeys.EV_PROVIDERS_ONLY) {
    /** Names typed into the former "Only these providers" field, split into networks the list has (their ids) and the rest. */
    fun split(names: String): Pair<List<String>, List<String>> {
        val ids = LinkedHashSet<String>(); val rest = ArrayList<String>()
        for (n in names.split(',').map { it.trim() }.filter { it.isNotEmpty() }) 
            // (one town's Stadtwerke stays its own name: the entry in the list stands for all of them)
            find(n)?.takeUnless { it.id == "stadtwerke" && !n.equals("stadtwerke", true) }?.let { ids += it.id } ?: rest.add(n)
        return all.map { it.id }.filter { it in ids } to rest
    }

    // company-form words left off a raw operator name, so it fits the narrow stop list
    private val legalForm = Regex("(?i)[\\s,]+(gmbh|mbh|ag|se|kg|ohg|ug|b\\.v\\.|bv|ltd\\.?|s\\.a\\.|sas|s\\.r\\.l\\.|aktiengesellschaft|und co\\.?\\s*kg|& co\\.?\\s*kg|co\\.?\\s*kg)(?=\\W|$).*$")

    /** The network to show for [n]: a known operator's label, else its operator as given (without "GmbH" etc.), else null. */
    fun label(n: Nearby): String? {
        val raw = n.op?.trim().orEmpty()
        val clean = raw.replace(legalForm, "").trim().ifEmpty { raw }.take(30)
        val o = find(n.op) ?: find(n.place.name)
        // "Stadtwerke" alone says little: the town in the operator's name ("Stadtwerke München") is kept
        if (o != null && !(o.id == "stadtwerke" && clean.isNotEmpty())) return o.label
        return clean.ifEmpty { null }
    }
}
