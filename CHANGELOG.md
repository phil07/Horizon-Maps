## Unreleased

### New
- Auto mit Anhänger als Fahrzeug (Einstellungen > Routen und Fahrzeug): mit den Maßen des Gespanns, 80 oder 100 km/h und ohne Lkw-Fahrverbote.
  EN: Car with trailer as a vehicle (Settings > Routes & vehicle): with the size of both together, 80 or 100 km/h, and without lorry bans.
- Ladepreise: Viele Säulen in Deutschland zeigen ihren Preis je kWh, und die Ladestopps einer Route ihre ungefähren Kosten. Eigene Preise je Anbieter und günstigere Ladestopps stellst du unter Tanken und Laden ein.
  EN: Charging prices: many chargers in Germany show their price per kWh, and the charging stops of a route what they roughly cost. Set your own prices by network and cheaper stops under Fuel & charging.
- Vignetten und Streckenmaut zeigen ihren Preis. Mit HERE-Schlüssel siehst du auch die ungefähre Maut der gewählten Route.
  EN: Vignettes and section tolls show their price. With a HERE key you also see roughly what the chosen route costs in tolls.
- Wohnmobil und Gespann: Warnung vor steilen Strecken ab 10 %, und Stellplätze nur kostenlos, mit Strom oder mit Entsorgung.
  EN: Motorhome and trailer: a warning about steep roads from 10%, and only pitches that are free, have power or waste disposal.
- Über 3,5 t sagt die App Lkw-Überholverbote an.
  EN: Over 3.5 t the app announces stretches with no overtaking for lorries.

### Improved
- Elektroauto: Ist der Akkustand unterwegs älter als 15 Minuten, weist die App darauf hin und plant Ladestopps mit etwas mehr Reserve.
  EN: Electric car: when the battery level is older than 15 minutes on a drive, the app says so and plans charging stops with a little more in hand.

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
