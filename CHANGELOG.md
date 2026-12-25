## Unreleased

### New
- Android Auto: Die nächste Abbiegung bleibt unten in der Leiste stehen, wenn du zur Musik oder einer anderen App wechselst. Tippe darauf, um zurückzukommen.
  EN: Android Auto: the next turn stays in the car's bar when you switch to your music or another app. Tap it to come back.
- Ruhigere Verkehrsfarben: „Nur stärkeren Verkehr zeigen“ lässt leichtes Stocken weg, etwa an Ampeln.
  EN: Calmer traffic colours: "Only show heavier traffic" leaves out light slowing, such as at traffic lights.
- Meilen und Yards als Einheit, auf dem Bildschirm und in den Ansagen.
  EN: Miles and yards as a unit, on screen and spoken.

### Improved
- Kommende Tempolimits: Jedes hat jetzt sein eigenes Schild auf der Karte, und sie bleiben stehen, bis du daran vorbei bist.
  EN: Speed limits ahead: each now has its own sign on the map, and they stay until you have passed them.
- Zuhause und Arbeit: Tippe auf den leeren Knopf und nimm deinen Standort oder suche die Adresse.
  EN: Home and Work: tap the empty button to use where you are now, or search for the address.
- Kennen die Online-Routen deine Straße nicht, rechnet die App mit der geladenen Karte weiter, statt immer wieder neu zu planen.
  EN: Where the online routes don't know the road you're on, the app carries on with the downloaded map instead of planning again and again.
- 3D-Gebäude und Straßenlaternen sind nachts besser zu erkennen, und fehlende Gebäude erscheinen, sobald neuere Daten da sind.
  EN: 3D buildings and street lamps are easier to see at night, and missing buildings appear as soon as newer data has arrived.

### Fixed
- Die Tastatur klappt nicht mehr von selbst über Zuhause und Arbeit auf, sondern nur, wenn du ins Suchfeld tippst.
  EN: The keyboard no longer opens by itself over Home and Work, only when you tap the search bar.
- Ein früher an die App geschickter Ort startet keine alte Route mehr, wenn du die App über die Liste der letzten Apps öffnest.
  EN: A place sent to the app earlier no longer brings back an old route when you open the app from the list of recent apps.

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
