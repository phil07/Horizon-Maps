package com.headunit.launcher

/**
 * The kinds of place the search knows by name ("Apotheke", "gym", "Zoo in der Nähe"). Typed and confirmed with the keyboard's search key,
 * they open the round buttons' list with its numbered pins on the map ([NavEngine.submitSearch]).
 */
internal object PoiKinds {

    /**
     * A kind of place: its OpenStreetMap filter (for Overpass), the word TomTom's category search understands (null: TomTom isn't asked),
     * its name, and the round button that already looks for it, where there is one.
     */
    class Kind(val osm: String, val tomtom: String?, private val de: String, val en: String, private val button: String? = null) {
        val label: String get() = Lang.t(de, en)
        /** What [NavEngine.loadNearby] is asked for: the round button's own kind, else this one by its name. */
        val nearby: String get() = button ?: (FIND + en)
    }

    private const val FIND = "find="

    /** The kind [NavEngine.loadNearby] was asked for, when it is one of these and not a round button's. */
    fun ofNearby(kind: String?): Kind? = if (kind != null && kind.startsWith(FIND)) byName[kind.removePrefix(FIND)] else null

    /** What was typed, without "in der Nähe", "the nearest"…; [near]: it had such words, so it's meant round you, even on a route. */
    class Asked(val words: String, val near: Boolean)

    private const val VERB = "(?:wo (?:ist|sind|gibt es)|where is|where are|finde?|suche?|zeige? mir)"
    private const val ARTICLE = "(?:(?:der|die|das|den|the|eine?n?|an?) )?"
    private val before = Regex("^(?:$VERB )?$ARTICLE(?:nächste[nrsm]?|nächstgelegene[nrsm]?|nearest|closest) ")
    private val verb = Regex("^$VERB $ARTICLE")
    private val after = Regex(" (?:hier )?(?:(?:in der nähe|in meiner nähe|in der umgebung|in meiner umgebung|um mich herum)(?: von (?:mir|hier))?|hier|near me|near here|near ?by|close by|close to me|around me|around here" +
        "|à proximité|près de moi|près d'ici|cerca de m[ií]|cerca de aquí|vicino a me|qui vicino|nelle vicinanze|in de buurt)$")

    fun asked(q: String): Asked {
        val w = q.trim().lowercase().trimEnd('.', '?', '!').replace(Regex("\\s+"), " ")
        val end = w.replace(after, "")
        val start = end.replace(before, "")
        return Asked(start.replace(verb, "").trim(), start != w)
    }

    /** The kind [words] (in lower case) names, or null. */
    fun named(words: String): Kind? = byWord[words.replace('é', 'e')]

    private fun k(osm: String, tomtom: String?, de: String, en: String, vararg words: String, button: String? = null) = Kind(osm, tomtom, de, en, button) to words.toList()

    private fun shop(v: String) = if ('|' in v) "[\"shop\"~\"^($v)$\"]" else "[\"shop\"=\"$v\"]"
    private fun amenity(v: String) = "[\"amenity\"=\"$v\"]"
    private fun leisure(v: String) = "[\"leisure\"=\"$v\"]"
    private const val OPEN = "[\"access\"!~\"^(private|no)$\"]"

    internal val all: List<Pair<Kind, List<String>>> = listOf(
        k("[\"shop\"=\"supermarket\"]", "supermarket", "Supermarkt", "Supermarket", "supermarkt", "supermärkte", "supermarket", "supermarkets", "lebensmittel", "einkaufen", "discounter", button = "groceries"),
        k("[\"shop\"=\"chemist\"]", "drugstore", "Drogerie", "Chemist", "drogerie", "drogerien", "drogeriemarkt", "drugstore", "chemist"),
        k(amenity("pharmacy"), "pharmacy", "Apotheke", "Pharmacy", "apotheke", "apotheken", "pharmacy", "pharmacies"),
        k("[\"shop\"=\"bakery\"]", "bakery", "Bäckerei", "Bakery", "bäcker", "bäckerei", "bäckereien", "baecker", "baeckerei", "bakery", "bakeries"),
        k("[\"shop\"=\"butcher\"]", "butcher", "Metzgerei", "Butcher", "metzger", "metzgerei", "fleischerei", "butcher"),
        k(shop("doityourself|hardware"), "hardware store", "Baumarkt", "DIY store", "baumarkt", "baumärkte", "hardware store", "diy", "diy store"),
        k("[\"shop\"=\"beverages\"]", "drinks shop", "Getränkemarkt", "Drinks shop", "getränkemarkt", "getränke", "getraenkemarkt"),
        k(shop("kiosk|convenience"), "convenience store", "Kiosk", "Kiosk", "kiosk", "späti"),
        k(amenity("fuel"), "petrol station", "Tankstelle", "Fuel station", "tankstelle", "tankstellen", "tanken", "petrol station", "petrol stations", "gas station", "gas stations", "fuel", button = "fuel"),
        k(amenity("charging_station"), "electric vehicle station", "Ladesäule", "Charging point", "ladesäule", "ladesäulen", "ladestation", "ladestationen", "charging station", "charging stations", "ev charging", button = "charging"),
        k(amenity("parking"), "parking", "Parkplatz", "Car park", "parkplatz", "parkplätze", "parkhaus", "parken", "tiefgarage", "car park", "parking", button = "parking"),
        k(amenity("restaurant"), "restaurant", "Restaurant", "Restaurant", "restaurant", "restaurants", "gaststätte"),
        k(amenity("fast_food"), "fast food", "Imbiss", "Fast food", "imbiss", "fast food", "fastfood"),
        k(amenity("cafe"), "cafe", "Café", "Cafe", "cafe", "cafes", "kaffee", "coffee", button = "coffee"),
        k(amenity("atm"), "atm", "Geldautomat", "Cash machine", "geldautomat", "geldautomaten", "bankautomat", "atm", "cash machine", "bargeld"),
        k(amenity("bank"), "bank", "Bank", "Bank", "bank", "banken"),
        k(amenity("hospital"), "hospital", "Krankenhaus", "Hospital", "krankenhaus", "krankenhäuser", "klinik", "notaufnahme", "hospital", button = "hospital"),
        k(amenity("doctors"), "doctor", "Arzt", "Doctor", "arzt", "ärzte", "hausarzt", "doctor"),
        k(amenity("dentist"), "dentist", "Zahnarzt", "Dentist", "zahnarzt", "dentist"),
        k(amenity("toilets"), "public toilet", "Toilette", "Toilets", "toilette", "toiletten", "wc", "toilet", "toilets", button = "toilets"),
        k("[\"tourism\"~\"^(hotel|motel|guest_house)$\"]", "hotel", "Hotel", "Hotel", "hotel", "hotels", "übernachtung"),
        k(amenity("post_office"), "post office", "Post", "Post office", "post", "postfiliale", "post office"),
        k(amenity("parcel_locker"), "parcel locker", "Packstation", "Parcel locker", "packstation", "paketstation", "parcel locker"),
        k("[\"shop\"=\"hairdresser\"]", "hairdresser", "Friseur", "Hairdresser", "friseur", "frisör", "hairdresser", "barber"),
        k(amenity("car_wash"), "car wash", "Waschanlage", "Car wash", "waschanlage", "waschstraße", "autowäsche", "car wash"),
        k("[\"shop\"=\"car_repair\"]", "repair facility", "Werkstatt", "Car repair", "werkstatt", "autowerkstatt", "car repair"),
        k(amenity("police"), "police station", "Polizei", "Police", "polizei", "police", "police station"),
        k(amenity("cinema"), "cinema", "Kino", "Cinema", "kino", "kinos", "cinema"),
        k("[\"shop\"=\"mall\"]", "shopping center", "Einkaufszentrum", "Shopping centre", "einkaufszentrum", "mall", "shopping centre", "shopping center"),
        k("[\"shop\"=\"electronics\"]", "electronics", "Elektronik", "Electronics", "elektronik", "elektromarkt", "electronics"),
        k("[\"leisure\"=\"playground\"]", "playground", "Spielplatz", "Playground", "spielplatz", "spielplätze", "playground"),
        k("[\"leisure\"~\"^(swimming_pool|water_park)$\"][\"access\"!=\"private\"]", "swimming pool", "Schwimmbad", "Swimming pool", "schwimmbad", "hallenbad", "freibad", "swimming pool"),
        // sport and free time
        k(leisure("fitness_centre"), null, "Fitnessstudio", "Gym", "fitnessstudio", "fitnessstudios", "fitness studio", "fitness", "fitnesscenter", "gym", "gyms", "fitness centre", "fitness center"),
        k(leisure("park") + OPEN, null, "Park", "Park", "park", "parks", "stadtpark"),
        k("[\"tourism\"=\"zoo\"]", "zoo", "Zoo", "Zoo", "zoo", "zoos", "tierpark", "wildpark"),
        k("[\"tourism\"=\"museum\"]", "museum", "Museum", "Museum", "museum", "museen", "museums"),
        k(amenity("theatre"), "theater", "Theater", "Theatre", "theater", "theatre"),
        k("[\"tourism\"=\"theme_park\"]", "amusement park", "Freizeitpark", "Theme park", "freizeitpark", "freizeitparks", "theme park", "amusement park"),
        k(leisure("sauna"), null, "Sauna", "Sauna", "sauna", "saunas"),
        k("[\"sport\"~\"climbing\"][\"leisure\"=\"sports_centre\"]", null, "Kletterhalle", "Climbing centre", "kletterhalle", "boulderhalle", "bouldern", "climbing centre", "climbing gym"),
        k(leisure("bowling_alley"), null, "Bowling", "Bowling", "bowling", "bowlingbahn", "bowling alley"),
        k(leisure("miniature_golf"), null, "Minigolf", "Mini golf", "minigolf", "mini golf", "crazy golf"),
        // shopping
        k(shop("clothes|boutique"), null, "Kleidung", "Clothes shop", "kleidung", "klamotten", "bekleidung", "modegeschäft", "clothes", "clothes shop", "clothing store"),
        k(shop("shoes"), null, "Schuhe", "Shoe shop", "schuhe", "schuhgeschäft", "schuhladen", "shoes", "shoe shop", "shoe store"),
        k(shop("furniture"), null, "Möbelhaus", "Furniture shop", "möbel", "möbelhaus", "furniture", "furniture shop", "furniture store"),
        k(shop("florist"), null, "Blumenladen", "Florist", "blumen", "blumenladen", "florist", "flowers"),
        k(shop("books"), null, "Buchladen", "Bookshop", "buchladen", "buchhandlung", "bücher", "bookshop", "book shop", "bookstore"),
        k(shop("pet"), null, "Tierbedarf", "Pet shop", "tierbedarf", "tierhandlung", "zoohandlung", "pet shop", "pet store"),
        k(shop("garden_centre"), null, "Gartencenter", "Garden centre", "gartencenter", "gärtnerei", "garden centre", "garden center"),
        k(shop("optician"), null, "Optiker", "Optician", "optiker", "brillen", "optician"),
        k(shop("toys"), null, "Spielwaren", "Toy shop", "spielwaren", "spielzeug", "spielzeugladen", "toy shop", "toy store", "toys"),
        k(shop("bicycle"), null, "Fahrradladen", "Bike shop", "fahrradladen", "fahrradgeschäft", "fahrradwerkstatt", "bike shop", "bicycle shop"),
        // health and services
        k(amenity("veterinary"), "veterinarian", "Tierarzt", "Vet", "tierarzt", "tierärzte", "tierklinik", "vet", "veterinarian"),
        k("[\"healthcare\"=\"physiotherapist\"]", null, "Physiotherapie", "Physiotherapist", "physiotherapie", "physiotherapeut", "krankengymnastik", "physiotherapist", "physio"),
        k(amenity("townhall"), null, "Rathaus", "Town hall", "rathaus", "bürgeramt", "town hall"),
        k(amenity("library"), "library", "Bücherei", "Library", "bücherei", "bibliothek", "stadtbücherei", "library"),
        k(shop("laundry"), null, "Waschsalon", "Launderette", "waschsalon", "launderette", "laundromat", "laundry"),
        k(amenity("car_rental"), null, "Autovermietung", "Car rental", "autovermietung", "mietwagen", "car rental", "car hire"),
        k("[\"amenity\"=\"recycling\"][\"recycling_type\"=\"centre\"]", null, "Recyclinghof", "Recycling centre", "recyclinghof", "wertstoffhof", "recycling centre", "recycling center"),
        k(amenity("school"), "school", "Schule", "School", "schule", "schulen", "school", "schools"),
        k(amenity("kindergarten"), null, "Kindergarten", "Nursery", "kindergarten", "kita", "nursery"),
        // on the way
        k(amenity("bar"), null, "Bar", "Bar", "bar", "bars", "cocktailbar"),
        k("[\"amenity\"~\"^(pub|biergarten)$\"]", null, "Kneipe", "Pub", "kneipe", "kneipen", "biergarten", "pub", "pubs"),
        k("[\"amenity\"=\"ice_cream\"]", null, "Eisdiele", "Ice cream", "eisdiele", "eis", "eiscafe", "ice cream"),
        k("[\"tourism\"=\"camp_site\"]", null, "Campingplatz", "Campsite", "campingplatz", "campingplätze", "camping", "campsite", "campground"),
        k("[\"tourism\"=\"caravan_site\"]", null, "Wohnmobilstellplatz", "Motorhome pitch", "wohnmobilstellplatz", "wohnmobilstellplätze", "stellplatz", "stellplätze", "motorhome pitch", button = "camp"),
        k("[\"highway\"~\"^(services|rest_area)$\"]", "rest area", "Rastplatz", "Services", "rastplatz", "rastplätze", "raststätte", "raststätten", "autohof", "rest area", "rest stop", "services", button = "services"),
        k("[\"amenity\"=\"drinking_water\"]", null, "Trinkwasser", "Drinking water", "trinkwasser", "trinkbrunnen", "drinking water"),
        k("[\"railway\"~\"^(station|halt)$\"][\"station\"!~\"^(subway|light_rail|monorail)$\"]", "railway station", "Bahnhof", "Railway station", "bahnhof", "bahnhöfe", "railway station", "train station"),
        k("[\"aeroway\"=\"aerodrome\"][\"iata\"]", "airport", "Flughafen", "Airport", "flughafen", "flughäfen", "airport"),
        k("[\"tourism\"=\"viewpoint\"]", null, "Aussichtspunkt", "Viewpoint", "aussichtspunkt", "aussichtspunkte", "aussicht", "viewpoint"),
    )

    private val byWord: Map<String, Kind> = HashMap<String, Kind>().apply { for ((kind, words) in all) for (w in words) put(w, kind) }
    private val byName: Map<String, Kind> = all.associate { it.first.en to it.first }
}
