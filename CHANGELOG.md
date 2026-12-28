## Unreleased

### New
- Willkommen in einer neuen Region: eine Meldung, wenn du in ein anderes Bundesland oder Land fährst, bei einem Land mit Tempolimits und Notruf. Abschaltbar unter Einstellungen › Warnungen.
  EN: Welcome to a new region: a message when you cross into another state or country, with the speed limits and emergency number for a country. Can be switched off in Settings › Alerts.
- Kontakte in der Suche (GitHub-Version): einschalten, Namen tippen und zur gespeicherten Adresse fahren. In der Play-Version wählst du beim Hinzufügen eines Ortes einen Kontakt aus.
  EN: Contacts in the search (GitHub version): switch it on, type a name and go to their saved address. In the Play version you pick a contact when adding a place.
- Ort oder Stadtteil unter dem Straßennamen, ohne Schlüssel. Einschalten unter Einstellungen › Anordnung und Tasten.
  EN: Town or district under the road name, with no key. Switch it on in Settings › Layout & buttons.
- Routenlinie bei Nacht: weicher oder dunkler, wenn sie dich blendet. Einstellungen › Pfeil und Routenlinie.
  EN: Route line at night: softer or darker if it dazzles you. Settings › Arrow & route line.
- „Walmart in der Nähe“ und andere Namen zeigen jetzt auch nummerierte Punkte auf der Karte, und die Suche nach Arten von Orten klappt in jeder Sprache der App.
  EN: "Walmart near me" and other names now show numbered pins on the map too, and searching for a kind of place works in every language of the app.

### Improved
- Übersichtlichere Einstellungen: Jede Seite zeigt zuerst das Wichtigste und was du geändert hast. Der Rest steht unter „Mehr Einstellungen“. Alles auf einmal: Einstellungen › Allgemein › Alle Einstellungen anzeigen.
  EN: Tidier settings: each page opens with the basics and what you have changed. The rest is under More settings. To see it all at once: Settings › General › Show all settings.
- Die Ersteinrichtung fragt jetzt auch Sprache, Fahrzeug, Antrieb, was du meiden willst, Aussehen und Warnungen ab.
  EN: The first setup now also asks for language, vehicle, fuel, what to avoid, the look and warnings.
- Ankunftszeiten lernen dein Tempo für schnelle und langsame Straßen getrennt, und das zählt schon bei der Routenauswahl.
  EN: Arrival times learn your pace for fast and slower roads separately, and it already counts when you choose a route.
- 3D-Bäume bis in die Ferne, ordentlicher verteilt und nicht mehr in Gebäuden.
  EN: 3D trees reach into the distance, are spaced more evenly and no longer stand in buildings.
- Android Auto: Routenauswahl als Karte links oben, größere Schrift bei Tempo, Ankunft und Warnungen. Der Tacho hat einen Ring, der sich bis zum Limit füllt (abschaltbar).
  EN: Android Auto: the route choice is a card at the top left, with larger speed, arrival time and alerts. The speedometer has a ring that fills up to the limit (can be switched off).
- Anzeige hinter dem Lenkrad: größerer Pfeil und die richtigen Fahrspuren.
  EN: Driver's display: a bigger arrow and the lanes to use.
- Autobahnausfahrten sind auf der Abbiegekarte als Ausfahrt mit ihrem Schild zu erkennen.
  EN: Motorway exits are shown on the turn card as an exit, with their sign.
- Fußwege als feine durchgehende Linien. Tausende fehlende Übersetzungen ergänzt.
  EN: Footpaths as thin solid lines. Thousands of missing translations added.

### Fixed
- Falsche Ausfahrt im Kreisverkehr und falsche Straßenseite am Ziel bei Offline-Routen, auch in Deutschland. Geladene Karten korrigiert die App von selbst.
  EN: Wrong roundabout exits and the wrong side of the road on offline routes, in Germany too. The app corrects downloaded maps by itself.
- Blitzer, die dir entgegenblicken, wurden teils nicht gemeldet, solche auf der Gegenfahrbahn dagegen schon.
  EN: Some cameras facing you were not warned about, while some on the other carriageway were.
- Stark geneigte Karte: keine Straßennamen und kein Auto mehr im Himmel, und das Heranzoomen endet, bevor die Karte zerfällt.
  EN: Map tilted far back: no more street names or your car in the sky, and zooming in stops before the map falls apart.
- Android Auto: Das Handydisplay darf während der Fahrt ausgehen, das spart Akku. Die eingestellte Neigung gilt jetzt bis 80°, und der Tacho rutscht auf kleinen Bildschirmen zurück in seine Ecke.
  EN: Android Auto: the phone's own screen may go off while driving, which saves battery. The tilt you set now works up to 80°, and on small screens the speedometer slides back into its corner.

## 1.0.246 — 2026-10-28

### Improved in-app updates
- Show the installed and available app versions in the update prompt.
- Display release notes in the update prompt when the release provides them.
- Show download progress as a percentage and downloaded/total megabytes.
- Improve update failure messages, including checksum verification failures, timeouts, and cancellations.
- Only open the APK in a browser when the device has no download service, avoiding a browser fallback that could bypass checksum verification after other download failures.
- Keep update detection working if `version.json` is missing or malformed by falling back to the version number in the release title or notes.

## Historical versions

Earlier builds were published by replacing assets on the single `app` release. Their original release notes and assets may not be recoverable from GitHub Releases. The new versioned-release history starts with the first successful publish using this workflow.
