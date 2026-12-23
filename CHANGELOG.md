## Unreleased

### New
- Eigene Blitzer: Fehlt ein fester Blitzer, trägst du ihn über „Melden“ ein. Er bleibt auf deinem Gerät und warnt wie die anderen. Antippen auf der Karte entfernt ihn.
  EN: Your own cameras: if a fixed camera is missing, add it with "Report". It stays on your device and warns like the others. Tap it on the map to take it off.
- Sprache der Ansagen: Sie kann jetzt anders sein als die der App (Einstellungen > Ton & Stimme).
  EN: Language of the directions: it can now differ from the app's (Settings > Sound & voice).
- Anderer Start: Tippe in der Routenauswahl auf „Von:“ und gib eine Adresse ein oder wähle einen deiner Orte.
  EN: Another start: tap "From:" on the route choice and type an address or pick one of your places.
- GPX-Dateien: Die Wegpunkte einer Datei werden Zwischenstopps der Route. Schon importierte Dateien dafür bitte neu importieren.
  EN: GPX files: a file's waypoints become stops on the route. Import files you already had again for this.
- Lkw: ADR-Tunnelcode B bis E für Gefahrgut (Einstellungen > Routen > Fahrzeug).
  EN: Lorry: ADR tunnel code B to E for dangerous goods (Settings > Routes > Vehicle).
- Straßen mit Spikereifen-Verbot meiden: für Stockholm, Göteborg und Uppsala.
  EN: Avoid streets closed to studded tyres: for Stockholm, Gothenburg and Uppsala.
- App-Farben vom Handy: Karten und Knöpfe in den Farben deines Hintergrunds, ab Android 12.
  EN: App colours from the phone: cards and buttons in your wallpaper's colours, on Android 12 and later.
- Statusleiste über der Karte: Uhr und Akku bleiben im Vollbild sichtbar.
  EN: Status bar over the map: the clock and battery stay visible in full screen.
- Symbole statt Wörter auf der Fahrtkarte, auch in Android Auto.
  EN: Pictures instead of words on the trip card, on Android Auto too.

### Improved
- Live-Verkehr: Auf den Straßen um dich gehen die Farben jetzt ineinander über, auch ohne Route.
  EN: Live traffic: on the roads round you the colours now run into each other, without a route too.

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
