# Datenschutzerklärung für Horizon Nav

Stand: 1. Januar 2027


## Verantwortlicher

Philipp Fischer
iphilipp07@gmail.com

## Grundsatz

Horizon Nav ist eine Navigations-App ohne eigenes Benutzerkonto, ohne Werbung und ohne Analyse- oder Tracking-Dienste. Sie baut auf dem freien Projekt [Horizon Maps von benbishop028-arch](https://github.com/benbishop028-arch/Horizon-Maps) auf, unten „Originalprojekt“ genannt. Einstellungen, Favoriten, Fahrten und eigene Meldungen werden nur auf deinem Gerät gespeichert. Damit die Navigation funktioniert, schickt die App aber Anfragen an die unten genannten Dienste. Dabei werden je nach Funktion dein ungefährer oder genauer Standort, ein Suchbegriff oder eine Route übertragen, außerdem technisch bedingt deine IP-Adresse.

## Berechtigungen

- **Standort (genau und ungefähr):** für Kartenposition, Routenführung, Warnungen und die Suche in der Nähe. Während einer Navigation nutzt die App den Standort auch, wenn sie im Hintergrund läuft; dafür zeigt Android eine dauerhafte Benachrichtigung.
- **Benachrichtigungen:** für die Navigations-Benachrichtigung, die Parkzeit mit ihrer Erinnerung und die Erinnerung an Termine und geplante Fahrten.
- **Android Auto (Navigation, Kartenfläche, Ladestand):** um die App im Auto anzuzeigen. Den Ladestand deines Elektroautos liest die App nur, wenn du das in Android Auto erlaubst, oder aus dem Widget deiner Auto-App (siehe unten). Bei einem Benziner oder Diesel liest sie auf dem gleichen Weg den Tankfüllstand für die Reichweitenwarnung. Beides bleibt auf dem Gerät.
- **Bluetooth (freiwillig):** um zu erkennen, mit welchem Auto sich das Handy verbindet, und um dir beim Trennen die zuletzt bekannte Position als Parkplatz zu merken. Gespeichert werden Name und Bluetooth-Adresse des Autos; beides bleibt auf dem Gerät und steht nur in einer Sicherung, die du selbst erstellst. In den Einstellungen abschaltbar.
- **Kalender (freiwillig):** nur wenn du „Termine als Ziel vorschlagen“ einschaltest. Die App liest die nächsten Termine auf dem Gerät, um einen mit Adresse als Ziel vorzuschlagen und dich ans Losfahren zu erinnern. Titel und Zeiten verlassen das Gerät nicht. Die Adresse geht an die Ortssuche (TomTom mit eigenem Schlüssel, sonst Photon und Nominatim), der gefundene Ort und deine zuletzt bekannte Position für die Fahrzeit an TomTom. In den Einstellungen abschaltbar.
- **Kontakte (freiwillig, nur GitHub-Version):** nur wenn du „Kontakte in der Suche finden“ einschaltest. Die App liest Namen und Adressen deiner Kontakte auf dem Gerät, damit du nach Personen suchen kannst. In der Google-Play-Version kann sie deine Kontakte nicht lesen: Dort wählst du einen einzelnen Kontakt in der Liste deines Geräts aus. Die Namen sendet diese Funktion nirgendwohin. Die Adresse eines Kontakts, den du suchst oder auswählst, geht an die Ortssuche (TomTom mit eigenem Schlüssel, sonst die OpenStreetMap-Dienste). Wo die Adressen liegen, merkt sich die App auf dem Gerät und löscht es, wenn du die Funktion ausschaltest. Was du ins Suchfeld tippst, wird wie immer online gesucht.
- **Start nach dem Einschalten:** damit eine laufende Parkzeit mit ihrer Erinnerung, die Erinnerung an eine geplante Fahrt und, falls eingeschaltet, die Erinnerung an Termine einen Neustart des Handys überstehen.
- **Installierte Apps sehen (nur GitHub-Version):** um die Widgets für den Ladestand aufzulisten. Die Liste verlässt das Gerät nicht.
- **Mikrofon:** nur für die Sprachsuche, wenn du sie antippst. Die Sprache wandelt der Spracherkennungsdienst deines Geräts in Text um.
- **Benachrichtigungszugriff (freiwillig):** um Titel und Bild des laufenden Lieds in der Medienleiste zu zeigen. Das bleibt auf dem Gerät.
- **Internet:** für Karten, Routen und die unten genannten Dienste.

## Startbildschirm, Rückblick und andere Apps

- **Widget „Deine Ziele“ (nur wenn du es anlegst):** Für die Fahrzeiten gehen deine zuletzt bekannte Position und bis zu vier deiner gespeicherten Orte an TomTom (nur mit eigenem Schlüssel), wenn du die App verlässt oder im Widget auf Aktualisieren tippst. Dafür und für Termine merkt sich die App auf dem Gerät, wo es war, als sie zuletzt offen war.
- **Akku-Rückblick:** Ziel, Strecke, Ladestand und Verbrauch der Fahrten mit einem Elektroauto bleiben auf dem Gerät. Du kannst sie in den Einstellungen löschen; in einer Sicherung stehen sie nur, wenn du selbst eine erstellst.
- **ABRP:** Tippst du bei einem Ort auf „ABRP“, übergibt die App diesen Ort an die App oder Webseite von A Better Routeplanner. Ohne Antippen geht nichts dorthin.

## Dienste, mit denen die App Daten austauscht

| Dienst | Wofür | Was übertragen wird |
| --- | --- | --- |
| OpenFreeMap | Karte | Kartenausschnitt |
| EOX (Sentinel-2) | Satellitenbilder, wenn keine andere Quelle verfügbar oder EOX gewählt ist | Kartenausschnitt, beim Vorabladen auch das Gebiet entlang der Route |
| Landesvermessungsämter der deutschen Bundesländer | Amtliche Luftbilder in Deutschland, wenn Satellit an ist und kein Schlüssel für eine andere Quelle eingetragen ist oder die Landesämter gewählt sind | Kartenausschnitt, beim Vorabladen auch das Gebiet entlang der Route |
| Esri, MapTiler (nur mit eigenem Schlüssel) | Satellitenbilder | Kartenausschnitt |
| TomTom (nur mit eigenem Schlüssel) | Routen, Suche, Verkehr, Satellitenbilder | Start, Ziel, Zwischenziele, Route, Position, Suchbegriffe, Kartenausschnitt; bei Elektroautos auch Verbrauch und Ladestand für die Routenberechnung |
| OpenStreetMap-Dienste: Overpass-Server (overpass-api.de, overpass.kumi.systems und overpass.private.coffee), Nominatim, Photon (komoot), routing.openstreetmap.de | Tempolimits, Kreisverkehre und Nummern der Autobahnausfahrten auf der Route, Tankstellen bei wenig Sprit, Orte in der Nähe, Angebote rund um deine Ladestopps, Öffnungszeiten deines Ziels (nicht bei Adressen, Kontakten, Zuhause und Arbeit; abschaltbar), Adresssuche, Fuß- und Radwege | Position oder Kartenausschnitt, Suchbegriffe, Start und Ziel, bei der Stopp-Suche auch Punkte entlang der Route |
| Met Office (nur mit eigenem Schlüssel) | Wetter in Großbritannien | Position auf etwa 10 m genau, dein Schlüssel |
| Open-Meteo, RainViewer | Wetter, Regenradar und, wenn die Terrain Tiles nicht antworten, Höhen entlang der Route | Position bzw. Kartenausschnitt, Punkte entlang der Route |
| Terrain Tiles (Amazon Web Services) | Geländeschattierung; bei Elektroautos Höhen entlang der Route für die Akkuschätzung; bei eingeschalteter Höhenanzeige die Höhe an deinem Standort, wenn das GPS sie nicht liefert | Kartenausschnitt; für Route und Höhenanzeige etwa 12 km große Kacheln. Sie bleiben auf dem Gerät gespeichert |
| Tankerkönig (nur mit eigenem Schlüssel) und amtliche Preisdienste in anderen Ländern (z. B. E-Control in Österreich, economie.gouv.fr in Frankreich, UK Fuel Finder, goriva.si in Slowenien, FuelWatch in Westaustralien), postcodes.io (Großbritannien) | Kraftstoffpreise, Postleitzahlen | Position bzw. Umkreis, Postleitzahl |
| Preislisten aller Tankstellen: OK, Shell, Circle K, Q8 und OIL! (Dänemark), kroatisches Wirtschaftsministerium, ANRE (Moldau), Régie de l'énergie (Québec), Gasvaktin über GitHub (Island), data.gov.my (Malaysia); Toilettenliste der Toilet Map (Großbritannien) | Kraftstoffpreise, öffentliche Toiletten | Nur der Abruf der Liste, keine Position |
| Ladesäulenregister der Bundesnetzagentur (abgefragt beim Kartendienst ArcGIS Online von Esri, USA) | Nur bei Elektroautos: Ladesäulen auf der Karte (abschaltbar) und für die Planung der Ladestopps, wenn der Akku nicht bis zum Ziel reicht | Kartenausschnitt; für die Planung die Route als Linie, ohne Start- und Zieladresse |
| Open Charge Map (nur mit eigenem Schlüssel) | Ladesäulen auf der Karte und für die Planung der Ladestopps | Kartenausschnitt, die Route als Linie, dein Schlüssel |
| MobiData BW, freie Ladepunkte in Deutschland | Freie Ladepunkte auf der Karte, in den Listen und kurz vor einem geplanten Ladestopp, nur bei Elektroautos | Die etwa 5 km großen Gebiete, in denen die angezeigten Ladesäulen liegen |
| Nur wenn eingeschaltet: transport.data.gouv.fr und data.gouv.fr (Frankreich), NDW (Niederlande), Brussels Mobility (Brüssel), GitHub (Tabelle für die Schweiz; Daten: Bundesamt für Energie) | Ladesäulen und freie Ladepunkte auf der Karte, nur bei Elektroautos | Nur der Abruf der Dateien, wenn die Karte die Gegend zeigt; keine Position |
| MobiData BW (Nahverkehrsgesellschaft Baden-Württemberg), ParkenDD (abschaltbar, nur in Deutschland und Umgebung) | Parkhäuser mit freien Plätzen auf der Karte, bei der Parkplatzsuche und am Ziel | MobiData BW: Mitte der Karte bzw. dein Ziel oder die gesuchte Stelle, auf etwa 100 m gerundet; ParkenDD: nur der Name der Stadt |
| Ville de Luxembourg, Stad Gent, Open Data Hub Südtirol (abschaltbar) | Parkhäuser mit freien Plätzen in Luxemburg, Gent und Südtirol | Nur der Abruf der ganzen Datei, wenn die Karte oder dein Ziel dort ist; keine Position |
| MobiData BW mit Daten der Toll Collect GmbH, nur wenn eingeschaltet | Freie Lkw-Stellplätze an deutschen Autobahnen | Auf etwa 1 km gerundete Position: dein Standort oder ein Punkt auf der Route voraus |
| Nager.Date (abschaltbar) | Hinweis auf Feiertage beim Start einer Route und ob dein Ziel an einem Feiertag geöffnet hat | Nur Land und Jahr; keine Position |
| Eigener Server dieser App (Cloudflare Workers, Cloudflare Inc.), nur wenn du deine Ankunft teilst | Live-Link zu deiner Fahrt | Siehe Abschnitt „Ankunft teilen“ |
| Eigener Server dieser App (Cloudflare Workers, Cloudflare Inc.) (abschaltbar) | Von Fahrern gemeldete Tempolimits | Siehe Abschnitt „Gemeldete Tempolimits“ |
| BMW Group (Deutschland), Volvo Cars (Schweden), Smartcar Inc. (USA), nur wenn du das Konto einrichtest | Akkustand, Reichweite und Ladestatus deines Elektroautos | Deine Anmeldung und deine Schlüssel, Fahrzeugkennung; siehe Abschnitt „Hersteller-Konto“ |
| Deutscher Wetterdienst (abschaltbar) | Unwetterwarnungen in Deutschland | Punkte entlang der nächsten Stunde der Route bzw. deine Position, auf etwa 100 m gerundet |
| GeoSphere Austria (abschaltbar) | Unwetterwarnungen in Österreich | Bis zu sechs Punkte der Route bzw. deine Position, auf etwa 1 km gerundet |
| National Weather Service (USA) und Environment and Climate Change Canada (Kanada) (abschaltbar) | Unwetterwarnungen in den USA und in Kanada | USA: bis zu sechs Punkte der Route bzw. deine Position, auf etwa 1 km gerundet; Kanada: das Rechteck um diese Strecke |
| Japan Meteorological Agency (abschaltbar) | Unwetterwarnungen in Japan | Nur der Abruf einer Datei, die für alle gleich ist, ohne deine Position |
| Meteoalarm (abschaltbar) | Unwetterwarnungen in den übrigen Ländern Europas und in Israel | Nur der Abruf der Datei des Landes, ohne deine Position |
| Autobahn GmbH des Bundes | Baustellen, Sperrungen, Warnungen, Falschfahrer und Baustellen-Tempolimits auf deutschen Autobahnen | Welche Autobahn (z. B. „A3“), ohne deine Position |
| NDW (Niederlande) | Verkehrsmeldungen in den Niederlanden | Nur der Abruf der Datei, ohne deine Position |
| NDW (Niederlande) (abschaltbar) | Geplante Brückenöffnungen in den Niederlanden | Nur der Abruf der Datei, ohne deine Position |
| MobiData BW, Vlaams Verkeerscentrum (Belgien) und Transport for NSW (Australien) (abschaltbar) | Baustellen, Sperrungen und Verkehrsmeldungen in Baden-Württemberg, Flandern und New South Wales | Nur der Abruf der Dateien, wenn du dort unterwegs bist; keine Position |
| OpenHolidays API | Schulferien: ob Schulwarnungen und bestimmte Tempolimits gelten | Nur Land und Tag; das Bundesland bestimmt das Handy selbst, keine Position |
| GitHub (GitHub Inc., USA), Unfallschwerpunkte (abschaltbar; Daten: Unfallatlas der Statistischen Ämter) | Hinweis vor Unfallschwerpunkten in Deutschland | Nur der Abruf einer Datei, die für alle gleich ist; keine Position |
| Open Data Hub Südtirol und Autostrada del Brennero (Italien) | Webcams an der A22, wenn deine Route dort entlangführt | Nur der Abruf der Liste und der Bilder, die du öffnest; keine Position |
| Panoramax (panoramax.xyz und die Server seiner Teilnehmer; nur auf Tippen) | Straßenfoto eines Ortes | Ein Ausschnitt von etwa 90 m um den geöffneten Ort. Mit eigenem Mapillary-Token wird danach auch Mapillary gefragt |
| Transitous (transitous.org; nur auf Tippen) | Bus- und Bahnverbindungen bei Park+Ride | Bis zu drei Parkplätze, das Ziel und die Uhrzeit; nicht deine Position |
| Mangrove (Open Reviews Association; abschaltbar) | Bewertungen auf der Ortskarte | Ein Ausschnitt von etwa 200 m um einen Ort mit Namen, den du öffnest |
| OpenStreetMap-Hinweise (openstreetmap.org; nur wenn du einen sendest) | Kartenfehler melden | Die Stelle und dein Text. Beides wird öffentlich, ohne deinen Namen |
| Dein eigener WebDAV-Speicher, zum Beispiel Nextcloud (nur wenn du ihn einrichtest) | Gespeicherte Orte auf mehreren Geräten | Zuhause, Arbeit, eigene Orte und Favoriten sowie deine Anmeldung bei diesem Speicher. Das Passwort liegt verschlüsselt auf dem Gerät |
| Rijkswaterstaat (über PDOK, Niederlande) | Tempolimits auf niederländischen Autobahnen und Schnellstraßen | Kartenausschnitt von etwa 300 m um deine Position |
| Statens vegvesen (Norwegen) | Tempolimits in Norwegen | Kartenausschnitt von etwa 450 m um deine Position |
| GitHub (GitHub Inc., USA), Mautstellen und Blitzer in Norwegen (Daten: Statens vegvesen) | Maut in der Routenauswahl, Blitzerwarnung | Nur der Abruf von Dateien, die für alle gleich sind; keine Position |
| Warnportal des Bundes, warnung.bund.de (abschaltbar) | Katastrophen- und Hochwasserwarnungen in Deutschland | Nur der Abruf der Dateien, keine Position |
| Wikipedia (nur bei der Suche nach Sehenswertem) | Sehenswürdigkeiten | Ein Punkt in deiner Nähe oder bis zu vier Punkte der Route |
| Pegelonline der Wasserstraßen- und Schifffahrtsverwaltung (abschaltbar) | Pegelstände auf der Ortskarte | Welcher Pegel abgefragt wird, wenn ein geöffneter Ort höchstens 4 km entfernt ist |
| HERE (nur mit eigenem Schlüssel) | Tempolimits; Maut der gewählten Route (abschaltbar) | Tempolimits: deine letzten bis zu fünf Positionen; Maut: Start, Ziel und bis zu 20 Punkte der Route; jeweils dein Schlüssel |
| MobiData BW, Ladepreise in Deutschland (abschaltbar) | Preis je kWh an Ladesäulen, nur bei Elektroautos | Position der angezeigten Ladesäulen und der geplanten Ladestopps |
| GitHub (GitHub Inc., USA), Ladepreise in den Niederlanden und der Schweiz (abschaltbar; Daten: NDW, Bundesamt für Energie) | Preis je kWh an Ladesäulen, nur bei Elektroautos | Nur der Abruf einer Datei, die für alle gleich ist; keine Position |
| Mapillary (Meta, USA; nur mit eigenem Token) | Tempolimits von Schildern auf Straßenfotos | Kartenausschnitt von etwa 2 km um deine Position, dein Token |
| DGT (Spanien) | Verkehrsmeldungen in Spanien | Nur der Abruf der Datei, ohne deine Position |
| Meldungs-Server des Originalprojekts (Cloudflare Workers, Cloudflare Inc.) | Meldungen anderer Fahrer (Stau, Polizei, Unfall usw.) | Siehe Abschnitt „Geteilte Meldungen“ |
| Dateispeicher des Originalprojekts (Cloudflare R2) (abschaltbar) | Begrüßung in einer neuen Region oder einem neuen Land; Ort hinter dem Straßennamen, falls eingeschaltet | Welche Dateien geladen werden (Felder von bis zu etwa 150 km); für alle gleich |
| Dateispeicher des Originalprojekts (Cloudflare R2) | Listen der Umweltzonen, Blitzer und Abschnittskontrollen (für alle gleich), Fahrspuren, 3D-Wahrzeichen und Suchdateien für die Offline-Suche; kleine Suchdateien für weitere Orte auf der Karte (abschaltbar); ohne TomTom-Schlüssel auch kleine Such- und Straßendateien sowie Sperrungen und Baustellen in mehreren Ländern (etwa England, Frankreich und die Niederlande); zusätzliche 3D-Gebäude in Quadraten bis etwa 50 km; freie Ladesäulen; ab und zu die Listen der Umweltzonen und der Blitzer (für alle dieselben Dateien) | Welche Kartenteile, Wahrzeichen bzw. Gebiete geladen werden: Fahrspuren etwa 11 km, Ladesäulen und Sperrungen etwa 28 km groß, Straßendateien rund um Start und Ziel und entlang der Strecke. Damit ist ungefähr erkennbar, in welcher Gegend du bist oder planst; keine Suchbegriffe, Adressen oder Routen |
| ntfy.sh (nur wenn du Handy und Radio koppelst) | Ziele vom Handy ans Radio senden | Das Ziel, verschlüsselt mit deinem Kopplungscode |
| GitHub (GitHub Inc., USA) | Offline-Pakete (aus dem Originalprojekt), 3D-Wahrzeichen (Ersatz), Fahrzeugliste (Open EV Data), Preisliste für Vignetten, Streckenmaut und Autobahnmaut in Italien, Portugal, Japan, Taiwan und Südkorea (gerechnet wird auf dem Gerät), Updates | Nur der Abruf der Dateien |
| GeoNames | Ortsnamen für die Offline-Suche | Nur der Abruf der Dateien |

Die Anbieter verarbeiten die Daten nach ihren eigenen Datenschutzbestimmungen. Einige sitzen in den USA; dorthin werden Daten dann auf Grundlage der jeweiligen Garantien des Anbieters (z. B. Standardvertragsklauseln, EU-US Data Privacy Framework) übermittelt.

## Dein übliches Tempo

Damit die Ankunftszeit stimmt, lernt die App, wie schnell du im Vergleich zur Zeit der Route fährst: einige Summen ohne Orte und ohne Datum. Sie bleiben auf dem Gerät und werden gelöscht, wenn du „Mein übliches Tempo lernen“ in den Einstellungen ausschaltest.

## Ladestand aus dem Widget

Für ein Elektroauto kannst du das Widget der App deines Autoherstellers auswählen. Die App liest Ladestand und Reichweite daraus auf deinem Gerät und sendet sie an keinen eigenen Dienst. Ist „Widget automatisch aktualisieren“ eingeschaltet, stößt die App das Widget regelmäßig an; dann fragt die App des Herstellers bei dessen Server nach, nach dessen Datenschutzbestimmungen.

## Hersteller-Konto

Wenn du unter Einstellungen > Tanken und Laden ein Konto bei BMW oder Mini, Volvo oder Smartcar einrichtest, holt die App Akkustand, Reichweite und Ladestatus deines Elektroautos dort ab. Dafür nutzt du dein eigenes Konto und deine eigenen Entwicklerschlüssel. Du meldest dich im Browser auf der Seite des Anbieters an; dein Passwort sieht die App nicht, sie erhält nur Zugangs- und Erneuerungstoken.

- **Gespeichert:** Secret, Schlüssel und Tokens liegen verschlüsselt auf deinem Gerät, ebenso bei Smartcar deine Nutzer- und Verbindungs-ID. Die Fahrzeugnummer (VIN) bleibt ebenfalls auf dem Gerät. Tokens, Nutzer-ID und VIN kommen nie in eine Sicherung, Secret und Schlüssel nur, wenn du die Schlüssel ausdrücklich mitsicherst; dann mit deinem Passwort verschlüsselt.
- **Wann abgerufen wird:** nur solange die App offen ist, eine Route läuft oder Android Auto verbunden ist, im eingestellten Abstand.
- **Wer die Daten bekommt:** Die Anfragen gehen direkt vom Gerät an den Hersteller bzw. an Smartcar, das sie an den Hersteller weiterleitet. Es gibt keinen Server der App dazwischen.
- **Abmelden:** Die App beendet die Anmeldung bei Volvo und Smartcar und entfernt bei BMW ihren Datencontainer. Danach löscht sie Tokens und Fahrzeugdaten auf deinem Gerät. Die Freigabe bei BMW entfernst du selbst im My-BMW-Portal; die App weist dich darauf hin. Wechselst du den Anbieter, werden auch die alten Schlüssel gelöscht.

## Ankunft teilen

Tippst du während einer Route auf „Ankunft teilen“ (in Android Auto unter „Hier melden“), erstellt die App einen Live-Link auf dem Server dieser App. Er läuft bei Cloudflare und wird vom Verantwortlichen dieser App betrieben. Das geschieht nur auf deinen Tipp hin; unter Einstellungen > Orte und Fahrten kannst du den Live-Link ganz abschalten, dann entsteht nur eine Nachricht mit der Ankunftszeit.

- **Gesendet wird:** beim Erstellen und danach alle 30 Sekunden deine Position, Fahrtrichtung, Ankunftszeit und Reststrecke, dazu eine zufällige Kennung deiner Installation und, falls eingetragen, dein Name. Das Ziel wird nicht gesendet.
- **Wer es sieht:** jeder, der den Link hat. Die Seite lädt ihre Karte von OpenStreetMap und ein Skript von unpkg.com; diese Dienste sehen die IP-Adresse der Person, die den Link öffnet.
- **Ende:** bei der Ankunft, beim Beenden der Route oder mit „Teilen beenden“. Danach, oder 30 Minuten nach der letzten Meldung, zeigt die Seite deine Position nicht mehr. Der Server löscht die Fahrt etwa einen Tag nach der letzten Meldung.

## Gemeldete Tempolimits

Tempolimits, die Fahrer melden, liegen auf dem Server dieser App (Cloudflare), betrieben vom Verantwortlichen dieser App. Abschalten kannst du das unter Einstellungen > Tempo und Limits > „Von Fahrern gemeldete Limits“; dann wird nichts abgefragt und nichts gemeldet.

- **Abfrage (Standard: an):** Steht die Tempolimit-Quelle auf Auto, fragt die App während der Fahrt nach den Meldungen für das Gebiet um dich, in einem groben Raster von etwa 10 km, mit einer jedes Mal neuen zufälligen Kennung.
- **Melden (nur wenn du tippst):** Gesendet werden Ort, Fahrtrichtung, das Tempolimit und eine zufällige Kennung, die nur für diese Meldungen gilt. Sie sorgt dafür, dass jedes Gerät einmal zählt. Andere Fahrer sehen sie nicht.
- **Dauer:** Meldungen zählen ein Jahr lang, ältere immer weniger.

## Geteilte Meldungen

Der Meldungs-Server wird vom Entwickler des Originalprojekts betrieben, nicht vom Verantwortlichen dieser App.

- **Meldungen anderer sehen (Standard: an):** Die App fragt den Server nach dem Gebiet, das die Karte zeigt, und nach der Strecke vor dir, in einem groben Raster von etwa 10 km.
- **Eigene Meldungen teilen (nur wenn du zustimmst):** Gesendet werden Art, Ort, Fahrtrichtung und eine zufällige Kennung, die auf deinem Gerät erzeugt wird. Mit derselben Kennung werden Antworten wie „Noch da“ oder „Weg“ gesendet. In den Einstellungen kannst du eine neue Kennung erzeugen. Der Server speichert sie nur verschlüsselt in einer Form, die täglich wechselt.
- **Weitergabe an Pusula Maps (nur wenn du extra zustimmst):** Das Originalprojekt tauscht seit dem 31. Dezember 2026 Meldungen mit Pusula Maps aus, einer anderen Navi-App eines anderen Entwicklers. Es gehen nur Meldungen an Pusula Maps, für die du zugestimmt hast: Art, Ort, Fahrtrichtung (falls bekannt), Zeitpunkt, Ablaufzeit, wie viele Fahrer „Noch da“ oder „Weg“ gemeldet haben, und eine Nummer nur für diese Meldung. Nicht weitergegeben werden deine zufällige Kennung, Name, E-Mail, IP-Adresse, Route und Geschwindigkeit. Ausschalten kannst du es jederzeit unter Einstellungen > Warnungen > Meldungen anderer Fahrer; das gilt für alle Meldungen danach. Meldungen von Pusula-Fahrern erscheinen auch auf deiner Karte. Die App selbst verbindet sich nie mit Pusula Maps, nur die beiden Server tauschen sich aus.
- **Löschung:** Meldungen werden gelöscht, wenn sie ablaufen (je nach Art nach unter einer Stunde bis zu einigen Tagen), Antworten nach 15 Tagen.

Sehen und Teilen schaltest du unter Einstellungen > Warnungen ab. Sind beide aus, baut die App dafür keine Verbindung zum Server auf.

## Fehlerberichte

Die App sendet keine Absturzberichte automatisch. Wenn du in den Einstellungen selbst ein Problem meldest, öffnet die App ein vorausgefülltes Formular auf GitHub; was du dort absendest, bestimmst du selbst.

## Speicherdauer und Löschen

Für eine passende Ankunftszeit merkt sich die App Start, Ziel, Uhrzeit und Dauer deiner letzten 300 Fahrten. Das bleibt auf dem Gerät. Löschen kannst du es unter Einstellungen > Tanken und Laden > „Gelerntes vergessen“. Außerdem merkt sie sich, wo und in welcher Richtung das Auto zuletzt angehalten hat, damit der Pfeil beim Start richtig zeigt. Blitzer-Dateien, die du lädst, bleiben auf dem Gerät. Feste Blitzer, die du selbst einträgst, speichert sie mit Ort und Richtung. Auch das bleibt auf dem Gerät.

Alle lokal gespeicherten Daten löschst du, indem du die App-Daten in den Android-Einstellungen löschst oder die App deinstallierst.

## Deine Rechte

Du hast nach der DSGVO das Recht auf Auskunft, Berichtigung, Löschung, Einschränkung der Verarbeitung, Datenübertragbarkeit und Widerspruch. Wende dich dazu an die oben genannte Kontaktadresse. Außerdem kannst du dich bei einer Datenschutz-Aufsichtsbehörde beschweren.

## Rechtsgrundlage

Die Verarbeitung erfolgt, um die von dir genutzten Funktionen bereitzustellen (Art. 6 Abs. 1 lit. b DSGVO), und beim Teilen eigener Meldungen mit deiner Einwilligung (Art. 6 Abs. 1 lit. a DSGVO).
