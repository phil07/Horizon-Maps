## Unreleased

### New
- Schräge Dächer: Häuser in deiner Nähe haben jetzt passende Dächer. Abschaltbar unter „3D & Licht“. Höhere Gebäude haben auch am Tag Fenster.
  EN: Sloped roofs: houses near you now have roofs that fit. They can be switched off under 3D & light. Taller buildings have windows by day too.
- Kein GPS: In Parkhäusern sagt die Karte, wenn das Signal weg ist, und springt nicht mehr auf eine grobe Schätzung ein paar Straßen weiter.
  EN: No GPS: in car parks the map says when the signal is gone, and no longer jumps to a rough guess streets away.
- „Maut nur in bestimmten Ländern vermeiden“ wirkt jetzt auch auf Online-Routen.
  EN: "Avoid tolls only in" now works with online routes.

### Improved
- Die Karte läuft in Städten flüssiger, 3D-Wahrzeichen und Symbole erscheinen schneller.
  EN: The map runs more smoothly in cities, and 3D landmarks and icons show sooner.
- Neue Kartenfarben: warme, helle Gebäude am Tag, dunklere Nächte, weiches Mondlicht und sanfte Uferlinien.
  EN: New map colours: warm, light buildings by day, darker nights, soft moonlight and gentle shorelines.
- Neue 3D-Modelle für Ampeln, Straßenlaternen, Blitzer und Bäume.
  EN: New 3D models for traffic lights, street lamps, speed cameras and trees.
- Ruhigere Karte unterwegs: Auf einer Route bleiben nur Orte sichtbar, die dir beim Fahren helfen, mit Symbolen in eigenen Farben.
  EN: Calmer map on a route: only places that help while driving stay visible, with icons in their own colours.
- Die Routenlinie verläuft in Kurven und Kreiseln rund, und die grüne Spur ist so breit wie die Route.
  EN: The route line is smooth through bends and roundabouts, and the green lane is as wide as the route.
- Aufgeräumter: Im Hochformat sitzt „Zentrieren“ zwischen Kompass und Zoom, und die Reihe mit Zuhause und Arbeit lässt sich zu weiteren Orten schieben.
  EN: Tidier: in portrait, Re-centre sits between the compass and zoom, and the Home and Work row slides to your other places.
- Das Tempolimit kommt immer automatisch aus allen Quellen. Die Auswahl der Quelle ist entfallen.
  EN: The speed limit always comes from all sources automatically. The source setting is gone.

### Fixed
- Absturz beim Bewegen der Karte behoben, während die App gespeicherte 3D-Gebäude aufräumte.
  EN: Fixed a crash while moving the map, when the app was tidying its saved 3D buildings.
- Nach der Rückkehr in die App zeigt die Karte wieder, wo du gerade bist.
  EN: When you come back to the app, the map shows where you are now.
- Verschwundene 3D-Wahrzeichen sind zurück, und die Schalter für Wahrzeichen, Laternen und Ampeln wirken sofort.
  EN: Missing 3D landmarks are back, and the switches for landmarks, street lamps and traffic lights work straight away.
- Dein Pfeil verzerrt sich weit herausgezoomt nicht mehr, und die Pfeile für scharfe Kurven sind wieder gut lesbar.
  EN: Your arrow no longer stretches when zoomed far out, and sharp turn arrows are easy to read again.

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
