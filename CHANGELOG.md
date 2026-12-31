## Unreleased

### New
- Android Auto mit Drehregler: Während der Fahrt gibt es den neuen Knopf „Deine Fahrt“. Damit fügst du Tankstellen, Raststätten oder Ladesäulen als Stopp hinzu, entfernst Zwischenstopps und wählst andere Routen. Schalte dafür unter Einstellungen › Android Auto „Suchleiste und Orte auf der Karte“ aus.
  EN: Android Auto with a rotary knob: a new Your trip button while driving. Add petrol stations, services or chargers as a stop, take stops off and pick other routes. Switch off "Search bar and places on the map" in Settings › Android Auto for it.

### Fixed
- Android Auto mit Drehregler: Einstellungen und Ortslisten öffnen sich immer so, dass der Regler sie erreicht, auch wenn der Bildschirm im Stand einmal auf Tippen reagiert hat.
  EN: Android Auto with a rotary knob: settings and lists of places always open where the knob can reach them, even if the screen once took a tap while parked.
- Eigenes 3D-Modell: Auf der Karte behält es die Farben seines Bildes. Bisher erschien es oft ganz grau.
  EN: Your own 3D model keeps the colours of its picture on the map. It often came out all grey.
- Die Abbiegekarte zeigt immer die nächste echte Abbiegung. Vorher stand dort nach dem Losfahren oft ein Pfeil geradeaus, nur weil die Straße ihren Namen wechselt.
  EN: The turn card always shows the next real turn. After setting off it often had an arrow straight on, only because the road changes its name.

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
