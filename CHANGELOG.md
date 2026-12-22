## Unreleased

### New
- Neuer Unterbau: Die App baut jetzt auf dem aktuellen Horizon Maps von benbishop028-arch auf (freie Software, GPL-3.0), ohne Abo und ohne Spendenaufruf. Neu sind unter anderem das Horizon-Design, eine eigene Karte ohne Mapbox-Konto mit 3D-Wahrzeichen, die auch offline geht, und Meldungen anderer Fahrer.
  EN: New foundation: the app is now based on the current Horizon Maps by benbishop028-arch (free software, GPL-3.0), with no subscription and no donation card. New things include the Horizon look, the app's own map with no Mapbox account and with 3D landmarks, which also works offline, and reports from other drivers.
- Online-Routen, Suche und Verkehr mit TomTom: Dafür reicht jetzt dein TomTom-Schlüssel, ein Mapbox-Token wird nicht mehr gebraucht. Ohne Schlüssel oder ohne Netz kommen die Routen aus dem geladenen Offline-Paket.
  EN: Online routes, search and traffic with TomTom: your TomTom key is all it takes now, a Mapbox token is no longer needed. Without a key or a connection, routes come from the downloaded offline pack.
- Akkustand auf der Karte: Ladestand und Reichweite deines Elektroautos stehen wieder über dem Tempo, auf dem Handy und in Android Auto, und laufen zwischen zwei Messwerten mit der Verbrauchsrechnung weiter. Unter 20 % wird die Anzeige orange, unter 10 % rot.
  EN: Battery level on the map: your electric car's charge and range are back above the speed, on the phone and in Android Auto, and keep moving between two readings with the battery use estimate. Under 20% the display turns amber, under 10% red.

### Improved
- Akkustand und Verbrauch: Der Akkustand aus dem Widget deiner Auto-App ist weiter dabei, ebenso die ganze Verbrauchsrechnung mit Tempo, Kälte, Heizung, Steigung, Wind, Nässe und Stau und allem, was sie über dein Auto gelernt hat. Auch die Ladestopp-Vorschläge rechnen jetzt damit.
  EN: Battery level and use: the battery level from your car app's widget is still there, and so is the whole estimate with speed, cold, heating, hills, wind, wet roads and traffic, and everything it has learned about your car. The charging stop suggestions use it now too.
- Deine Einstellungen, Orte, Schlüssel, eigenen Routen und Offline-Pakete werden übernommen.
  EN: Your settings, places, keys, own routes and offline packs are carried over.
- Einige Funktionen der bisherigen App fehlen noch und kommen mit den nächsten Updates zurück, zum Beispiel die Planung mehrerer Ladestopps, der Parkschein-Timer und die Fahrzeugprofile.
  EN: Some features of the previous app are still missing and return with the next updates, such as planning several charging stops, the parking timer and the vehicle profiles.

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
