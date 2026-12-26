## Unreleased

### Improved
- Android Auto: Die Abbiegekarte bleibt groß, auch wenn das Abbiegen noch weit weg ist (Einstellungen › Android Auto). Der Pfeil für das übernächste Abbiegen und dein Tempo sind größer, und die Knöpfe der Fahrtkarte stehen in einer Zeile, wenn sie passen.
  EN: Android Auto: the turn card stays full size when the turn is far away (Settings › Android Auto), the arrow for the turn after and your speed are bigger, and the trip card's buttons share one line when they fit.
- Android Auto: Zeitangaben an anderen Routen und Tempolimit-Schilder auf der Route sind deutlich größer.
  EN: Android Auto: the time labels on other routes and the speed limit signs on your route are much bigger.
- Straßennamen und Straßennummern: Sie erscheinen schon aus größerer Entfernung und an mehr Straßen. Der Name deiner Straße steht jetzt neben der Routenlinie.
  EN: Street names and road numbers show from further out and on more roads. The name of the road you're following is now beside the route line.

### Fixed
- Routen aus der heruntergeladenen Karte: Endet dein Gebiet kurz vor dem Ziel, etwa an einer Landesgrenze, ergänzt die App das letzte Stück oder plant neu, statt zu früh die Ankunft zu melden.
  EN: Routes from a downloaded map: when the area ends just before your destination, over a border say, the app adds the last stretch or plans again instead of saying you've arrived.
- Android Auto: Verschiebst du die Karte, bleibt dein Auto an seiner echten Position. Die 3D-Gebäude werden nicht mehr vor der Karte dunkel, und eine kurze Brücke schaltet am Tag nicht mehr auf Nacht um.
  EN: Android Auto: when you drag the map, your car stays at its real position. The 3D buildings no longer go dark before the map does, and a short bridge in daylight no longer turns the map dark.
- Zuhause und Arbeit: Sie kommen zurück, sobald die Tastatur weg ist, und die Tastatur öffnet sich nicht mehr von selbst.
  EN: Home and Work come back whenever the keyboard isn't up, and the keyboard no longer opens by itself.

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
