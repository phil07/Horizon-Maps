# Horizon Nav

Free sat nav for Android car head units, that also runs on Android Auto. No ads, no account and no tracking.

This app is based on **[Horizon Maps by benbishop028-arch](https://github.com/benbishop028-arch/Horizon-Maps)**, which most of it comes from, and adds its own features on top: see **[What this app adds](#-what-this-app-adds)** (auch auf Deutsch). Like the original it is free software under the [GPL-3.0](LICENSE).

⬇️ **[Download the latest version](https://github.com/phil07/Horizon-Maps/releases/tag/app)**: install the APK, and the app updates itself from then on.

⚙️ **[Every setting explained](SETTINGS.md)**: what each option in Settings does.

🔌 **[Using Horizon from other apps](INTEGRATION.md)**: for launcher and app developers: starting navigation and showing the next turn.

---

## ⭐ What this app adds

Everything here is on top of the original Horizon Maps (compared in December 2026). There is no Plus subscription, and nothing costs extra.

### 🔋 Electric cars
- **Battery level from the car maker's widget:** the app reads the charge from the home-screen widget of your car maker's app, with no login. Or sign in with your own BMW, Volvo or Smartcar account
- **A finer battery estimate:** the original learns from your drives and counts hills and cold too; here the wind, wet roads, your own style and the charging curve of your car model count as well
- **Charging stops for the quickest arrival,** often several short ones instead of a long one, or as few as possible if you like. They are planned again on the way when the battery or the route turns out different, or when nothing is free at the next one
- **Your own choice of charger:** tap a planned stop for others with their time, price and free points, on the phone and in Android Auto. It stays on the trip
- **Around each charging stop:** toilets, food, shops and a playground within a short walk, and a tip when driving a little slower saves a stop
- **At the charger:** a note when it's charged enough, and shortly before a blocking fee starts. What is to be left on arrival can be set in percent for each trip
- **Battery review:** what each drive was forecast to use against what it took, and your use week by week
- **What charging costs:** published prices for charging without a contract at many chargers in Germany, the Netherlands and Switzerland, with prices by the minute and blocking fees, your own prices for each network, and cheaper stops if you like
- **A note when the battery level is old,** and a little more in hand for the charging stops until a new one comes in
- **A reminder to warm the battery** before a planned fast charger, and any place handed to ABRP or your car's own app with one tap
- **Chargers on the map** with their power and, where it's published, how many are free, in all of Germany without a key (the official register, MobiData BW and more)
- **Live chargers count when charging stops are planned,** not only in the lists of chargers

### 🚦 Speed limits and warnings
- **Several sources vote on the speed limit:** OpenStreetMap, TomTom, HERE, Mapillary, official feeds and other drivers, including limits that only apply at certain times
- **German motorways:** roadworks, closures and wrong-way drivers from the Autobahn GmbH, and a reminder to form the rescue lane
- **Warnings without a route:** jams, accidents, closures and wrong-way drivers ahead on the road you are on
- **Emergency card:** road, direction and coordinates to read out, the call and the nearest hospital, on the phone and in Android Auto
- **Tap an official report to hide it:** not only those of Spain's DGT, also the German motorways', Baden-Württemberg's, Flanders', the Netherlands' and New South Wales'
- **Tap a roadworks or closure sign:** its road, when it ends and how long it is, without HERE, from TomTom and the official sources, on the phone and in Android Auto. A road you shut off yourself can be opened again right there
- **More official roadworks and closures:** in Baden-Württemberg away from the motorways too, in Flanders and in New South Wales
- **Norway's own road data:** posted speed limits and speed cameras from the road authority
- **Accident black spots in Germany:** a short note before places with several serious accidents in three years
- **School holidays:** no school warnings while they're on, and speed limits "except in the school holidays" read as they're meant
- **Official warnings** along your route: severe weather in nearly all of Europe, the USA, Canada and Japan, and in Germany floods, big fires and hazardous substances too
- **A hazard strip that follows your speed:** the next 1 km in town, 2 km on country roads and 3 km on the motorway (the original has two steps)

### 🧭 Routes
- **Borders:** which vignettes and section tolls the route needs, what they cost, routes without a vignette, and public holidays. In Norway also what the toll stations on the way cost at most, and in Japan, Taiwan and South Korea about what the motorways cost, with no key. In Italy, like the original, and in Portugal about what the motorways cost a car (with a TomTom key). With your own HERE key also the tolls by distance, such as in France
- **The waypoints of a GPX file** as real stops on the route (the original shows them as pins), or tap one to go straight there
- **The price at a fuel stop:** when a petrol station is a stop on your route, your fuel's price is on the turn card from 1 km before it, and on the stop's card once you're there
- **Toilets in the UK from the Toilet Map:** over 15,000, with which are free, accessible or have baby changing, looked up on the device
- **Speed camera files from other navigators:** TomTom (OV2), iGO, Garmin (CSV, ASC), GPX and KML, also in a ZIP, with the kind of camera and its limit
- **Open GPX files with the app** straight from WhatsApp, an e-mail or the file manager: the track is saved and shown on the map
- **Routes that go all the way:** where a downloaded area ends just before the destination, or TomTom doesn't know the last road, OpenStreetMap adds the last stretch
- **Best time to leave** as a bar chart, stops in the best order also where the roads aren't on your device yet (by how far apart they are), and routes that avoid jams even when they take longer
- **Your trip for cars with a rotary knob** and no touchscreen: stops along the route, your stops, other routes and the voice as Android Auto lists the knob can reach. Switch off *Search bar and places on the map* for it
- **Your petrol station brands also on the map:** the icons of the others can be hidden (in the original the brands only count in the lists)
- **Voice commands in Android Auto** and through Gemini or Google Assistant, not only on the phone
- **Round trips:** pick a time or a distance and a direction, and choose from up to three drives that end where they start
- **Motorhomes** as a vehicle of their own: height, width, length, weight and axle weight without the bans for lorries, with pitches (only free ones or with power if you like), waste disposal and LPG along the way, and a warning about steep roads
- **Cars with a trailer or caravan** as a vehicle of their own, with the size of both together and 80 or 100 km/h
- **Motorcycles** as a vehicle of their own, with winding routes and earlier rain warnings
- **Closed when you arrive:** the route choice says when your destination has closed by then or closes soon after, and a note comes up on the way if a delay makes it so
- **Appointments as destinations:** the original shows the next appointment too; here a notification also says when it is time to leave, with the app closed
- **German Umweltzonen:** the app knows whether your car has the green sticker, and only mentions or avoids them without one
- **Lorries:** no-overtaking stretches over 3.5 t announced (ADR tunnel codes B to E are in both apps)
- **Rules for big vehicles:** how a motorhome over 3.5 t pays tolls abroad, driving bans and a driving time clock for lorries, free lorry bays at German motorways, side wind, car parks that are too low, and roads closed to motorcycles
- **Motorway rest areas in Germany** with their room for cars and lorries, toilets, showers and food
- **Sights** nearby or along the way, from Wikipedia, and the water level of big rivers in Germany on a place's card
- **Bridges in the Netherlands:** a warning when a bridge on your route is likely to be open for ships as you get there
- **Webcams on the Brenner motorway** (A22) in the route options, while you're standing
- **Roads you shut off yourself:** hold on a road and your routes keep off it, for a day, some months or for good
- **Plus codes** in the search, also short ones with a town, worked out on the device
- **Routes in countries TomTom doesn't cover** (Japan, China, North and South Korea, the Palestinian territories, Western Sahara, Svalbard) on OpenStreetMap's roads, also with a TomTom key; in Japan with live traffic from TomTom's newer service where the key allows it. Trips to an airport end in front of the terminal, not at the runway
- **Tidier search results:** the same airport or town is listed only once, and places in Japan show the prefecture they are really in
- **More places on the map:** car rental, car sharing, car washes, gyms, special shops and other places the map's own data leaves out, without a key
- **Traffic lights on the map that face their own traffic** at junctions, also on the other carriageway and on side roads
- **More kinds in the search with pins on the map:** the original now has this too; here it knows over 60 kinds of place in English and German, from “parcel locker” to “ice cream”, and near me also means near you on a route
- **Report map mistakes** to OpenStreetMap inside the app, with no account (the original opens the web page)
- **Studded tyres:** can keep off the streets in Stockholm, Gothenburg and Uppsala where they are banned
- **Your own pace on familiar trips:** both apps learn how fast you usually drive; here a trip you have made before also goes by how long it took you then

### 🅿️ Car and parking
- **From the home screen:** a widget with your places and driving times, and Home and Work when you press and hold the app's icon
- **Several cars,** each with its own battery widget, maker account, motorhome or trailer sizes, and its own Android Auto sizes and card positions (the original keeps size, fuel, battery and arrow for each)
- **A map for your passenger:** the phone can show its own map while Android Auto shows one too
- **Car parks with free spaces** on the map (Germany and nearby cities, Luxembourg, Ghent and South Tyrol), and a parking timer that reminds you in time for the walk back
- **The reminder of a planned trip survives a restart** of the phone
- **Park and ride:** car parks outside the town on your way in, with the bus or train from there and when you arrive
- **Street photo and reviews of a place** from open sources (Panoramax, Mangrove), where there are any
- **Windscreen display:** the next turn, speed and limit mirrored, for the phone lying under the windscreen at night
- **The same saved places on several devices,** through your own Nextcloud or another WebDAV storage
- **Range on the tank** for petrol and diesel cars that give their fuel level over Android Auto
- **Trip log as PDF or table,** with business trips marked

### 🎨 Look and satellite
- **Neon look** for the whole app
- **More satellite photos:** the German state surveying offices, and Esri or MapTiler with your own key. The surveying offices' and the free Sentinel-2 photos can be kept on the device for the way ahead
- **Fewer words:** one short direction for a turn, two on a motorway, always or only while music or a podcast plays. Warnings stay
- **Directions in another language than the app,** and icons in place of words on the trip card
- **All the earlier map themes** as well as the new ones, and every theme and 3D car free in every edition, also on Google Play
- **Place icon size:** petrol stations, supermarkets and other places on the map from 50% to 250%, on the phone and in Android Auto separately (three sizes for both together in the original)
- **Roundabouts stay on the turn card until you're out of them:** the exit, its road and how far it still is, with the next turn announced only then (the original goes on to the next turn as you drive in)
- **Road name that suits your phone:** the name under your arrow sizes itself to how sharp the screen is, and *Road name size* adjusts it from there (the original only starts a little bigger on every phone)
- **A 3D arrow or car that keeps its size** when Map sharpness is turned down
- **Rain that leaves the route line whole:** the drops on the map don't break up the line and the turn arrow

### 🔑 Keys
- **Routes and search with nothing downloaded and no key** are free in every edition, also on Google Play
- **Test all your keys with one tap,** and back them up encrypted, on their own or with the rest of your settings

### ↔️ What only the original has
- **Horizon Maps Plus,** the paid subscription in its Google Play version, which brings online routes and traffic with no key of your own
- **Its test of its own live traffic,** worked out from buses and motorway signs around Southampton

Everything else new in the original is brought over regularly.

<details>
<summary><b>🇩🇪 Auf Deutsch: Was diese App zusätzlich kann</b></summary>

Alles hier kommt zum Original Horizon Maps dazu (verglichen im Dezember 2026). Es gibt kein Plus-Abo, und nichts kostet extra.

### 🔋 Elektroautos
- **Akkustand über das Widget des Herstellers:** Die App liest den Ladestand aus dem Startbildschirm-Widget der Hersteller-App, ganz ohne Anmeldung. Oder du meldest dich mit deinem eigenen Konto bei BMW, Volvo oder Smartcar an
- **Eine genauere Akku-Schätzung:** Aus deinen Fahrten lernen und Steigungen und Kälte einrechnen kann auch das Original. Hier zählen zusätzlich Wind, nasse Straßen, dein Fahrstil und die Ladekurve deines Automodells
- **Ladestopps für die schnellste Ankunft,** oft mehrere kurze statt eines langen, auf Wunsch auch möglichst wenige. Unterwegs plant die App neu, wenn Akku oder Strecke anders ausfallen oder am nächsten Stopp nichts frei ist
- **Säule selbst aussuchen:** Tippe auf einen geplanten Stopp und du siehst andere mit Zeit, Preis und freien Plätzen, am Handy und in Android Auto. Deine Wahl bleibt auf der Route
- **Rund um jeden Ladestopp:** WC, Essen, Einkaufen und Spielplatz in Laufnähe, dazu ein Tipp, wenn du mit etwas weniger Tempo einen Stopp sparst
- **Am Ladestopp:** eine Meldung, wenn genug geladen ist, und kurz bevor eine Blockiergebühr beginnt. Wie viel am Ziel übrig sein soll, stellst du je Fahrt in Prozent ein
- **Akku-Rückblick:** was für jede Fahrt berechnet war und was sie wirklich verbraucht hat, dazu dein Verbrauch pro Woche
- **Was das Laden kostet:** gemeldete Preise fürs Laden ohne Vertrag an vielen Säulen in Deutschland, den Niederlanden und der Schweiz, mit Minutenpreisen und Blockiergebühren, eigene Preise je Anbieter und auf Wunsch günstigere Ladestopps
- **Ein Hinweis bei altem Akkustand** und etwas mehr Reserve für die Ladestopps, bis ein neuer kommt
- **Eine Erinnerung ans Vorwärmen** des Akkus vor einem geplanten Schnelllader, und jeder Ort mit einem Tipp an ABRP oder die App deines Autos
- **Ladesäulen auf der Karte** mit Leistung und, wo es veröffentlicht wird, mit freien Plätzen, in ganz Deutschland auch ohne Schlüssel (Ladesäulenregister der Bundesnetzagentur, MobiData BW und weitere)
- **Live gemeldete Ladesäulen zählen auch bei der Planung der Ladestopps,** nicht nur in den Listen

### 🚦 Tempolimits und Warnungen
- **Mehrere Quellen stimmen über das Tempolimit ab:** OpenStreetMap, TomTom, HERE, Mapillary, amtliche Dienste und andere Fahrer, auch mit Limits, die nur zu bestimmten Zeiten gelten
- **Deutsche Autobahnen:** Baustellen, Sperrungen und Falschfahrer von der Autobahn GmbH, dazu eine Erinnerung an die Rettungsgasse
- **Warnungen auch ohne Route:** Stau, Unfälle, Sperrungen und Falschfahrer voraus auf deiner Straße
- **Notfallkarte:** Straße, Richtung und Koordinaten zum Vorlesen, Notruf und nächstes Krankenhaus, am Handy und in Android Auto
- **Amtliche Meldungen antippen und ausblenden:** nicht nur die der spanischen DGT, auch die der Autobahn GmbH, aus Baden-Württemberg, Flandern, den Niederlanden und New South Wales
- **Baustellen- und Sperrungsschilder antippen:** Straße, Ende und Länge ohne HERE, aus TomTom und den amtlichen Quellen, am Handy und in Android Auto. Selbst gesperrte Straßen lassen sich dort gleich wieder freigeben
- **Mehr amtliche Baustellen und Sperrungen:** in Baden-Württemberg auch abseits der Autobahn, in Flandern und in New South Wales
- **Norwegens eigene Straßendaten:** ausgeschilderte Tempolimits und Blitzer von der Straßenbehörde
- **Unfallschwerpunkte in Deutschland:** ein kurzer Hinweis vor Stellen mit mehreren schweren Unfällen in drei Jahren
- **Schulferien:** keine Schulwarnungen in den Ferien, und Tempolimits „außer in den Schulferien“ werden richtig gelesen
- **Amtliche Warnungen** entlang deiner Route: Unwetter in fast ganz Europa, den USA, Kanada und Japan und in Deutschland auch Hochwasser, Großbrände und Gefahrstoffe
- **Eine Gefahrenleiste nach Tempo:** 1 km in der Stadt, 2 km auf der Landstraße und 3 km auf der Autobahn (im Original zwei Stufen)

### 🧭 Routen
- **Grenzen:** welche Vignetten und Streckenmaut die Route braucht, was sie kosten, Routen ohne Vignette und Feiertage. In Norwegen auch, was die Mautstellen auf der Strecke höchstens kosten, und in Japan, Taiwan und Südkorea ohne Schlüssel, was die Autobahnen ungefähr kosten. In Italien, wie im Original, und in Portugal die ungefähren Autobahnkosten für Pkw (mit TomTom-Schlüssel). Mit eigenem HERE-Schlüssel auch streckenabhängige Maut, etwa in Frankreich
- **Wegpunkte einer GPX-Datei** als echte Zwischenstopps auf der Route (das Original zeigt sie als Punkte auf der Karte), oder antippen und direkt hinfahren
- **Spritpreis am Tankstopp:** Ist eine Tankstelle ein Stopp deiner Route, steht der Preis für deine Sorte ab 1 km davor auf der Abbiegekarte und dort auf der Karte des Stopps
- **Toiletten in Großbritannien aus der Toilet Map:** über 15.000, mit Angaben wie kostenlos, barrierefrei oder Wickeltisch, nachgesehen auf dem Gerät
- **Blitzer-Dateien aus anderen Navis laden:** TomTom (OV2), iGO, Garmin (CSV, ASC), GPX und KML, auch als ZIP, mit Art und Tempolimit
- **GPX-Dateien direkt mit der App öffnen,** aus WhatsApp, einer E-Mail oder dem Dateimanager: Die Strecke wird gespeichert und auf der Karte gezeigt
- **Routen bis vor die Tür:** Endet die heruntergeladene Karte kurz vor dem Ziel oder kennt TomTom die letzte Straße nicht, ergänzt OpenStreetMap das letzte Stück
- **Beste Abfahrtszeit** als Balken, Zwischenstopps in der besten Reihenfolge auch dort, wo die Straßen noch nicht auf dem Gerät sind (nach der Entfernung), und Routen, die Stau auch mit etwas Mehrzeit meiden
- **Fahrt-Menü für Autos mit Drehregler** ohne Touchscreen: Stopps entlang der Route, deine Zwischenstopps, andere Routen und die Ansagen als Android-Auto-Listen, die der Regler erreicht. Dafür „Suchleiste und Orte auf der Karte“ ausschalten
- **Deine Tankstellenmarken auch auf der Karte:** Die Symbole der anderen lassen sich ausblenden (im Original zählen die Marken nur in den Listen)
- **Sprachbefehle in Android Auto** und über Gemini oder Google Assistant, nicht nur am Handy
- **Rundtouren:** Dauer oder Strecke und eine Richtung wählen, dann unter bis zu drei Touren, die wieder am Start enden
- **Wohnmobil** als eigener Fahrzeugtyp: mit Höhe, Breite, Länge, Gewicht und Achslast, aber ohne Lkw-Fahrverbote, dazu Stellplätze (auf Wunsch nur kostenlose oder mit Strom), Entsorgung und Autogas unterwegs und eine Warnung vor steilen Strecken
- **Auto mit Anhänger oder Wohnwagen** als eigener Fahrzeugtyp, mit den Maßen des Gespanns und 80 oder 100 km/h
- **Motorrad** als eigener Fahrzeugtyp, mit kurvigen Strecken und früheren Regenwarnungen
- **Geschlossen bei Ankunft:** Die Routenauswahl zeigt, wenn dein Ziel dann schon zu hat oder kurz danach schließt, und unterwegs kommt ein Hinweis, falls es erst durch eine Verspätung so kommt
- **Termine als Ziel:** Den nächsten Termin zeigt auch das Original. Hier sagt dir zusätzlich eine Benachrichtigung, wann du losfahren solltest, auch wenn die App zu ist
- **Deutsche Umweltzonen:** Die App weiß, ob dein Auto die grüne Plakette hat, und nennt oder meidet sie nur ohne
- **Lkw:** Ansage von Überholverboten über 3,5 t (ADR-Tunnelcodes B bis E haben beide Apps)
- **Regeln für große Fahrzeuge:** womit ein Wohnmobil über 3,5 t im Ausland Maut zahlt, Fahrverbote und Lenkzeit-Uhr für Lkw, freie Lkw-Stellplätze an deutschen Autobahnen, Seitenwind, zu niedrige Parkhäuser und für Motorräder gesperrte Straßen
- **Rastplätze an deutschen Autobahnen** mit Pkw- und Lkw-Stellplätzen, Toiletten, Duschen und Gastronomie
- **Sehenswertes** in der Nähe oder entlang der Route aus Wikipedia, dazu der Pegelstand großer Flüsse in Deutschland auf der Ortskarte
- **Brücken in den Niederlanden:** eine Warnung, wenn eine Brücke auf deiner Route bei der Ankunft wahrscheinlich für Schiffe offen ist
- **Webcams an der Brennerautobahn** (A22) in den Routenoptionen, solange du stehst
- **Straßen selbst sperren:** Halte auf eine Straße, und deine Routen meiden sie, für einen Tag, ein paar Monate oder dauerhaft
- **Plus Codes** in der Suche, auch kurze mit Ortsnamen, direkt auf dem Gerät ausgerechnet
- **Routen in Ländern, die TomTom nicht unterstützt** (Japan, China, Nord- und Südkorea, palästinensische Gebiete, Westsahara, Spitzbergen) auf den Straßen von OpenStreetMap, auch mit TomTom-Schlüssel; in Japan mit Live-Verkehr über TomToms neueren Dienst, wenn der Schlüssel ihn erlaubt. Fahrten zum Flughafen enden vor dem Terminal statt an der Landebahn
- **Aufgeräumte Suche:** derselbe Flughafen oder Ort steht nur einmal in der Liste, und bei Zielen in Japan steht die richtige Präfektur
- **Mehr Orte auf der Karte:** Autovermietungen, Carsharing, Waschanlagen, Fitnessstudios, Fachgeschäfte und andere Orte, die in den Kartendaten fehlen, ohne Schlüssel
- **Ampeln auf der Karte, die zu ihrem Verkehr zeigen,** auch auf der Gegenfahrbahn und in Seitenstraßen
- **Mehr Arten bei der Suche mit Punkten auf der Karte:** Das kann inzwischen auch das Original. Hier kennt sie über 60 Arten von Orten auf Deutsch und Englisch, von „Packstation“ bis „Eisdiele“, und „in der Nähe“ sucht auch auf einer Route rund um dich
- **Kartenfehler melden:** direkt in der App an OpenStreetMap, ohne Konto (im Original öffnet sich die Webseite)
- **Spikereifen:** Die Route kann die Straßen in Stockholm, Göteborg und Uppsala meiden, in denen sie verboten sind
- **Dein eigenes Tempo auf bekannten Fahrten:** Wie schnell du üblicherweise fährst, lernen beide Apps. Hier zählt bei einer Fahrt, die du schon gemacht hast, zusätzlich, wie lange sie damals gedauert hat

### 🅿️ Auto und Parken
- **Vom Startbildschirm aus:** ein Widget mit deinen Zielen und Fahrzeiten, dazu Zuhause und Arbeit beim langen Druck auf das App-Symbol
- **Mehrere Autos,** jedes mit eigenem Akku-Widget, Herstellerkonto, Wohnmobil- oder Anhängermaßen und eigenen Größen und Kartenpositionen in Android Auto (das Original merkt sich je Fahrzeug Maße, Antrieb, Akku und Pfeil)
- **Karte für den Beifahrer:** Das Handy kann eine eigene Karte zeigen, während Android Auto auch eine zeigt
- **Parkhäuser mit freien Plätzen** auf der Karte (Deutschland und nahe Städte, Luxemburg, Gent und Südtirol) und eine Parkuhr, die dich rechtzeitig für den Rückweg erinnert
- **Die Erinnerung an eine geplante Fahrt übersteht einen Neustart** des Handys
- **Park+Ride:** Parkplätze vor der Stadt auf deinem Weg, mit Bus oder Bahn ab dort und deiner Ankunftszeit
- **Straßenfoto und Bewertungen zu einem Ort** aus offenen Quellen (Panoramax, Mangrove), sofern es dort welche gibt
- **Anzeige für die Windschutzscheibe:** nächste Abbiegung, Tempo und Limit gespiegelt, wenn das Handy nachts unter der Scheibe liegt
- **Dieselben Orte auf mehreren Geräten** über deine eigene Nextcloud oder einen anderen WebDAV-Speicher
- **Reichweite des Tanks** für Benziner und Diesel, die ihren Tankstand über Android Auto melden
- **Fahrtenliste als PDF oder Tabelle,** mit markierten Geschäftsfahrten

### 🎨 Aussehen und Satellit
- **Neon-Aussehen** für die ganze App
- **Mehr Satellitenbilder:** Luftbilder der deutschen Landesämter, mit eigenem Schlüssel auch Esri oder MapTiler. Die Bilder der Landesämter und die freien Sentinel-2-Bilder lassen sich für die Strecke vorab speichern
- **Weniger reden:** eine kurze Ansage je Abbiegung, auf der Autobahn zwei, immer oder nur solange Musik oder ein Podcast läuft. Warnungen bleiben
- **Ansagen in einer anderen Sprache als die App** und Symbole statt Text auf der Fahrtkarte
- **Alle früheren Kartendesigns** neben den neuen, und alle Designs und 3D-Autos in jeder Ausgabe kostenlos, auch bei Google Play
- **Größe der Ortssymbole:** Tankstellen, Supermärkte und andere Orte auf der Karte von 50 bis 250 %, am Handy und in Android Auto getrennt (im Original drei Stufen für beides zusammen)
- **Kreisverkehre bleiben auf der Abbiegekarte, bis du wieder draußen bist:** Ausfahrt, Straße und Entfernung bis dahin. Erst danach wird die nächste Abbiegung angesagt (das Original springt schon beim Hineinfahren weiter)
- **Straßenname passend zum Handy:** Der Name unter deinem Pfeil richtet seine Größe nach der Schärfe des Displays, und *Größe des Straßennamens* verändert sie von dort aus (das Original beginnt auf allen Handys nur etwas größer)
- **3D-Pfeil und 3D-Auto behalten ihre Größe,** auch wenn die Kartenschärfe heruntergestellt ist
- **Regen, der die Routenlinie heil lässt:** Die Tropfen auf der Karte zerreißen Linie und Abbiegepfeil nicht

### 🔑 Schlüssel
- **Routen und Suche ohne Download und ohne Schlüssel** sind in jeder Ausgabe kostenlos, auch bei Google Play
- **Alle Schlüssel mit einem Tipp testen** und verschlüsselt sichern, einzeln oder mit den übrigen Einstellungen

### ↔️ Was nur das Original hat
- **Horizon Maps Plus,** das kostenpflichtige Abo der Google-Play-Version, das Online-Routen und Verkehr ohne eigenen Schlüssel bringt
- **Den Test eines eigenen Live-Verkehrs,** berechnet aus Bussen und Autobahnschildern rund um Southampton

Alles andere Neue aus dem Original wird regelmäßig übernommen.

</details>

---

## Features

### 🗺️ The map
- A free 3D map from OpenStreetMap that needs no key: buildings, trees, thousands of real 3D landmarks, and optional 3D hills
- The road's real lanes and arrows drawn on the map close in, where they're known
- Your locator: a 3D car (saloon, hatchback, estate, SUV, pickup, van, sports, supercar, convertible, city car, off-roader, camper van, taxi, lorry or racing car) in any colour, an arrow, or your own picture
- 2D / 3D view, remembered between drives
- Day, night, auto and headlight-linked themes, plus satellite view
- Your zoom and North Up are remembered, and you can set your own default zoom
- Traffic overview when you're stopped (can be switched off)
- Zooms in on your lanes before junctions, exits and slip roads
- Live weather on the map: rain, snow, fog and a rain radar
- Trees that follow the seasons, with lights at Christmas and pumpkins at Halloween

### 🧭 Navigation
- Routes with live traffic when you add a TomTom key. Without a key you still get offline routes and OpenStreetMap search, and routes with nothing downloaded first (Germany and most of western Europe, the Americas, Africa, Asia, Russia, Australia and Oceania now, the rest of Europe as its files are added)
- Closures, roadworks and queues with no key in England, the Netherlands, France, Finland, Luxembourg, New Zealand, Western Australia, British Columbia, Quebec, Toronto and 21 US states
- Offline maps and offline routing for every country, several areas at once. Big countries can be downloaded a region at a time (a German state, an English county...), and the app suggests the area you're in
- Lane guidance on the turn card and on the map, plus a lane sign over the road at junctions
- The turn card gives the places on an exit sign a line of their own when they don't fit beside the road
- While an exit is still far off, the slim turn card already has its number and where it goes
- Closed roads on the traffic map and on your route dashed black and white with a no-entry sign, so they don't look like standing traffic
- Coming speed limits by the speedometer and on the route, or only as signs on the route
- Speed limits, speed cameras, average-speed zones and stop signs, with spoken warnings
- Your own speed cameras and speed-check zones, saved on your device only
- Speed camera files from other navigators (TomTom, iGO, Garmin, GPX, KML)
- Flock and other number-plate (ALPR) cameras shown on the map (can be switched off)
- Faster-route suggestions while you drive, or rerouting by itself with an announcement and a way back
- Avoid tolls, motorways or ferries, or tolls only in chosen countries
- A warning before low emission and clean air zones in many countries, and routes that avoid them
- Lorry (HGV) routes: enter your lorry's height, width, length, weight and axle weight, and routes avoid low bridges, weight limits and lorry bans, with a lorry check on each route, warnings for limits ahead, and lorry parks along the way
- Electric car planning: battery level, charge at arrival and charging stops, live charger availability, and Charging in place of the petrol button on the map page
- Fuel prices in the UK, France, Austria, Italy, Spain, Portugal, Slovenia, Germany, Denmark, Croatia (while the ministry keeps its list up), Iceland, Moldova, Québec, Mexico, Malaysia and parts of Australia, plus E85 (the UK, Germany, New South Wales and Tasmania need a free key of your own)
- A warning when the tank runs low, with the nearest station (petrol and diesel cars that give their fuel level over Android Auto)
- Petrol stations typed into the search box show their prices too, the cheapest marked, in the app's own language ("Tankstelle", "gasolinera"), on the phone and Android Auto
- One-tap stops along the route: fuel, charging, groceries, coffee, food, services and toilets
- Report police, crashes, hazards, broken-down cars, mobile cameras, roadworks and closed roads, on the head unit, phone or Android Auto, and share them with other Horizon drivers (you choose)
- Voice guidance with or without road names, km/h or mph, 12 or 24-hour clock
- Move the speed limit and speedometer to the bottom, middle or top of the screen

### 📱 Phone and car
- Full Android Auto support, with the same map page as the app, and search and reports from the car screen
- Cards on the driver's far side and the speed next to the driver on Android Auto, for left- and right-hand drive (or pick the side yourself)
- Save a trip on the phone for Android Auto: the car screen offers it the next time it connects
- Change the start or the destination right on the route choice, keeping your stops and leaving time
- English in British or American wording, on screen and in the voice
- Schedule routes planned from another address, as many as you like: a reminder when it's time to leave, even with the app closed, and a demo of it first
- Start a route from any address, saved or recent place
- Round car screens (a Mini's, for example): the cards, the speed and your arrow stay inside the circle
- The map on your driver's display (the screen behind the steering wheel), on cars whose Android Auto offers it
- The next turn in the notification, for car launchers and smartwatches that show navigation notifications
- Send a destination from your phone to the head unit
- Remembers where you parked (on the phone), with prices and opening hours for car parks at your destination
- Car parks with their free spaces on the map and in the parking search (Germany and nearby cities), and a note where the route needs a vignette or pays a section toll
- Resumes your trip if the head unit restarts mid-journey

---

## Installing

### On a head unit or phone
1. Download the APK from the [download page](https://github.com/phil07/Horizon-Maps/releases/tag/app) and open it.
2. Allow installing from unknown sources if it asks.
3. Open Horizon Nav and follow the setup: location permission, units, and your keys (see below).
4. For no-signal driving, download your area in **Settings › Offline maps**. "Near you" at the top of Choose an area suggests your region, which is a much smaller download than the whole country.

### On Android Auto
Android Auto only lists apps from outside the Play Store once you allow it:

1. Open Android Auto's settings on your phone (Settings › Connected devices › Android Auto, or the Android Auto app).
2. Scroll to the bottom and tap **Version** about 10 times until developer settings are on.
3. Open the ⋮ menu › **Developer settings**, and tick **Unknown sources**.
4. Back in Android Auto's settings, open **Customise launcher** and make sure **Horizon Nav** is ticked.

**Still not showing?** On some phones Android Auto ignores apps installed straight from the APK. Install it with one of these instead:

- **[KingInstaller](https://github.com/fcaronte/KingInstaller/releases)**: open the Horizon Nav APK with it. This has worked for most people who couldn't get it to show.
- **AAEnabler**: open the APK with it. If you use AAEnabler, update through it too. Updating from inside the app removes Horizon Nav from Android Auto, so the app saves new versions to your Downloads folder for AAEnabler to install instead.

Phones running **GrapheneOS, LineageOS** or other versions of Android without Google's own apps may not be able to show it on Android Auto at all. It still works on the phone itself.

### On iPhone (unofficial)
There's no official iPhone version, but **[peterdsp](https://github.com/peterdsp)** has made an independent iPhone and CarPlay app based on Horizon Nav: **[horizon-ios](https://github.com/peterdsp/horizon-ios)**. It's a separate project, not made or supported here, so please send questions and bug reports about it to that project.

---

## 🔑 Your free TomTom key (optional)

The map needs no key. A TomTom key adds online routes, the best address search, live traffic and sharp satellite photos. The app has no keys built in, so nothing goes through a server of mine. You add your own once, in **Settings › Keys & accounts**.

**TomTom**
1. Sign up at [developer.tomtom.com](https://developer.tomtom.com). On a phone, switching the browser to desktop view helps.
2. Open your dashboard and copy your API key (the default one is fine, with Routing and Search ticked).
3. Paste it into the TomTom box.

**Good to know**
- **Without a key** you still get the map, offline routes (download an area first, or let the app get the roads each trip needs by itself, where there are files for it), OpenStreetMap search and free satellite photos.
- **Cost:** TomTom has a free allowance that one person's driving won't use up.
- **One key on several devices** (phone and head unit) is fine.
- **Lorry and motorhome drivers:** add the TomTom key. It's the only online service that checks every measurement (length, axle weight and hazardous goods as well as height and weight).

---

## 🔒 Privacy: what leaves the car

No account, no ads and no tracking. The original project runs a small server for reports from other drivers and a store of map files that are the same for everyone; this app has a server of its own for live trip links and reported speed limits. Both servers can be switched off. The app talks directly to these services, and only for the feature you're using. The full details are in the [privacy policy](PRIVACY.md) ([auf Deutsch](docs/datenschutz.md)).

| Service | What it gets | What for |
|---|---|---|
| OpenFreeMap | The area of the map you're looking at (and your IP address, as with any website) | Map tiles, fonts and symbols |
| EOX | The area of satellite photo you're looking at, and along your route when photos are downloaded ahead | Free satellite photos |
| German state surveying offices | The same, inside Germany | Sharp official aerial photos (when no other source has a key, or chosen) |
| Esri, MapTiler (with your key) | The area of satellite photo you're looking at | Satellite photos |
| TomTom (with your key) | Your position and destination | Routes, search, traffic, satellite photos, speed limits |
| OpenStreetMap services (Overpass, Nominatim, Photon) | The area around you | Speed cameras, number-plate cameras, speed limits, the numbers of motorway exits on your route, lorry height and weight limits, traffic lights, search, the opening hours of your destination (not for addresses, contacts, Home and Work), and the "Near you" area suggestion |
| Open-Meteo, RainViewer | Your rough position (for electric cars also points along your route when the elevation tiles don't answer) | Weather and the rain radar (only when Live weather is switched on); for electric cars also the temperature and hills for the battery estimate |
| Terrain Tiles (Amazon Web Services) | Squares about 12 km across: along your route for electric cars, or the area of the map you're looking at with Hill shading on | Hills for the battery estimate, hill shading |
| Met Office (only with your key) | Your position to about 10 metres | Weather in the UK |
| Fuel price services (each country has its own) | The area you're searching | Fuel prices |
| Weather services (Deutscher Wetterdienst, GeoSphere Austria, National Weather Service, Environment Canada, Meteoalarm, Japan Meteorological Agency) | Rounded points along the next hour of your route (Meteoalarm and Japan: nothing about you) | Severe weather warnings (can be switched off) |
| Federal warning portal (warnung.bund.de) | Nothing about you | Disaster and flood warnings in Germany (can be switched off) |
| Wikipedia (only when you look for sights) | A point near you, or up to four along your route | Sights |
| Pegelonline (WSV) | Which river gauge is asked for, when one is near a place you open | Water levels (can be switched off) |
| Autobahn GmbH, NDW, Rijkswaterstaat, Statens vegvesen | The motorway's number; in the Netherlands and Norway an area of about 300 to 450 m around you | Roadworks, closures, rest areas, wrong-way drivers and speed limits |
| MobiData BW, Verkeerscentrum (Flanders), Transport for NSW, OpenHolidays, Open Data Hub | Nothing about you, or only the country | Roadworks and closures, school holidays, webcams on the Brenner motorway |
| Panoramax, Transitous (only when you ask) | The place you opened; Transitous also the car parks near it and the time | A street photo, connections for park and ride |
| Mangrove | The area of about 200 m around a named place you open | Reviews (can be switched off) |
| OpenStreetMap notes (only when you send one) | The place and your text, public | Map mistakes |
| Your own WebDAV storage (only when you set it up) | Your saved places | The same places on several devices |
| The original project's storage (files.hrznmaps.com) | Which files are downloaded, so roughly which area the map is showing or a trip goes through | Lanes, 3D landmarks, extra buildings, search and road files, live chargers, closures and roadworks, low emission zones, speed cameras |
| Charger registers (Bundesnetzagentur, Open Charge Map with your key, MobiData BW and others) | The area of the map or the line of your route, some nothing about you | Chargers and charging prices, for electric cars |
| MobiData BW, ParkenDD, Luxembourg City, Ghent, Open Data Hub | Your destination or the middle of the map, rounded, or only the city | Free parking spaces (can be switched off) |
| BMW, Volvo or Smartcar (only when you sign in) | Your sign-in with them | The car's battery level |
| HERE, Mapillary (only with your key) | Your last few positions, or the area around you; HERE also the start, end and points of a route you choose | Speed limits, the tolls of a route |
| GitHub | Nothing about you | Checking for and downloading updates |
| ntfy.sh | The place you send, under your pairing code | "Send to car" from your phone (only if you pair a phone) |
| Horizon report server (Cloudflare) | The map area you're looking at; your reports and Still there / Gone taps with a random ID, if you share | Reports from other drivers (can be switched off) |
| This app's server (Cloudflare) | The area around you on a grid of about 10 km; the limits you report, with a random ID; your trip while you share it | Speed limits reported by drivers, live trip links (can be switched off) |

**Stays on the device:** saved places, recent destinations, the trip log and your settings. Your own reports too, unless you choose to share them with other drivers.

**Works with no signal** (once you've downloaded an area): the map, routes, search for downloaded places and UK postcodes, speed limits, speed cameras and traffic lights.

**Where the offline data comes from:** maps, places, addresses, speed limits and cameras from OpenStreetMap (© OpenStreetMap contributors, ODbL). UK postcodes in the offline packs for Great Britain from Ordnance Survey's Code-Point Open, under the Open Government Licence: Contains Ordnance Survey data © Crown copyright and database right 2026. Contains Royal Mail data © Royal Mail copyright and database right 2026. Contains National Statistics data © Crown copyright and database right 2026. US ZIP codes in the US packs from the U.S. Census Bureau's ZIP Code Tabulation Areas (Gazetteer files, public domain).

**Needs signal:** live traffic, closures, online search, weather, fuel prices and updates.

---

## 🛠️ Troubleshooting

- **The APK download stops at 100% and never finishes:** this is the browser, not the app. Try another browser, or once it's installed, update from inside the app (Settings › About & backup).
- **Blank map:** the free map needs internet. Check you have signal, or download an area for offline use. TomTom features need your key in Settings › Keys & accounts.
- **"No signal" all the time, even though there is signal:** check the head unit's **date and time**. When they're wrong, every secure connection fails and looks like no signal.
- **Laggy on a slower head unit:** in Settings › Performance, lower the Map sharpness, and turn off Shadows and Trees in parks (Settings › 3D & light).
- **Phone getting hot or the battery draining on Android Auto:** set the frame rate to Auto (60 uses a lot of battery). The app also draws fewer frames by itself when the phone gets warm.
- **Driver's display shows only the app icon:** your car's Android Auto may not offer that screen to navigation apps. If it does but causes trouble, turn it off in the app's own settings on the car screen: Map on the driver's display.
- **An area says it "hasn't been built yet":** that region's pack isn't ready. Pick the whole country for now, or try again later.
- **Spoken directions missing:** check your device's text-to-speech voice is installed. If you hear the beeps but not the voice, try Settings › Sound & voice › Voice channel › Media.
- **Lorry or motorhome: "No route found":** no route could be found that your vehicle fits. Check the measurements in Settings › Routes & vehicle. These routes are only as good as the limits on the map, so always follow the road signs.

---

## 💬 Feedback and bug reports

Bug reports, ideas and screenshots are very welcome, in [GitHub Issues](https://github.com/phil07/Horizon-Maps/issues) or on Reddit.

The best way to report a problem: **Settings › About & backup › Feedback or a problem**. It sends a report with your app version and head unit details, which makes it much quicker to fix. Please include it in your issue.

⚠️ **Lane guidance** is the hardest part to get right. Some roads line up with the map's painted lanes and some don't, so tell me how it looks on yours.

See [CHANGELOG.md](CHANGELOG.md) for what's changed in each version.

---

## 🙌 Contributors

A big thank you to the people who have sent code to the original project, not just reports:

- **[yurividal](https://github.com/yurividal)**: Android Auto settings that apply straight away, the new speedometer positions and compact style, the split-screen trip bar, and wider Button and Card sizes ([#128](https://github.com/benbishop028-arch/Horizon-Maps/pull/128)); then the search and settings cards, voice search, the routes box and the app's look on the car screen ([#144](https://github.com/benbishop028-arch/Horizon-Maps/pull/144))
- **[Smile9799](https://github.com/Smile9799)**: fixes that got the app's automatic tests compiling and passing again

Thanks for all the testing! 🙏

---

## 📄 Licence

Horizon Nav is free software under the **[GNU General Public License v3.0](LICENSE)**. You can use, study, change and share it, and anything you build from it and share must also be released under the GPL with its source code.
