## Unreleased

### New
- Ziel bei der Routenauswahl ändern: Tippe auf das Ziel und wähle eine andere Adresse oder einen gespeicherten Ort. Start, Zwischenstopps und Abfahrtszeit bleiben, Ladestopps werden neu geplant.
  EN: Change the destination while choosing a route: tap it to pick another address or saved place. Your start, stops and leaving time stay, and charging stops are planned again.
- Amerikanisches Englisch: „English (US)“ unter Einstellungen › Allgemein › Sprache, auf dem Bildschirm und in den Ansagen.
  EN: American English: pick English (US) in Settings › General › Language for traffic circle, highway, gas and more, on screen and in the voice. Phones set to US English in the US get it by themselves.

### Improved
- Die Suche in den Einstellungen findet auch amerikanische Wörter wie „highway“.
  EN: Settings search finds settings by their American names too, and you can say "avoid highways".

### Fixed
- Route planen: Das Fenster springt nicht mehr, während du die Uhrzeit drehst.
  EN: Scheduling a route: the panel no longer jumps while you spin the time.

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
