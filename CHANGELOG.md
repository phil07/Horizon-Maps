## Unreleased

### New
- Suchergebnisse zeigen jetzt, ob ein Geschäft gerade geöffnet ist und wann es schließt oder öffnet, am Handy und in Android Auto. Dafür brauchst du einen TomTom-Schlüssel.
  EN: Search results now show whether a shop is open right now and when it closes or opens, on the phone and in Android Auto. This needs a TomTom key.
- Die Ankunftszeit richtet sich jetzt auch mit Internet nach dir: Ab der dritten Fahrt auf derselben Strecke zur ähnlichen Uhrzeit zählt, wie lange du vorher gebraucht hast, sonst dein gewohntes Tempo. Staus zählen weiter mit. Alles Gelernte bleibt auf dem Gerät und lässt sich in den Einstellungen löschen.
  EN: The arrival time now adapts to you with a connection too: from the third trip on the same route at a similar time of day it counts how long you took before, otherwise your usual pace. Traffic jams still count. What is learned stays on the device and can be cleared in the settings.
- Alle Schlüssel testen: Unter Einstellungen > Schlüssel & Konten prüfst du alle eingetragenen API-Schlüssel auf einmal.
  EN: Test all keys: Settings > Keys & accounts checks every API key you entered in one go.

### Fixed
- Der Hinweis, wann du für Zuhause oder Arbeit losfahren solltest, lernt jetzt auch aus Fahrten mit Internet. Bisher zählten nur Fahrten mit Offline-Routen.
  EN: The hint for when to leave for home or work now learns from trips with a connection too. Until now only trips on offline routes counted.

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
