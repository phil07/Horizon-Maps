## Unreleased

### Improved
- Kreisverkehr-Symbol: Straßen, die nur hineinführen, erscheinen nicht mehr als Ausfahrt.
  EN: Roundabout symbol: roads that only lead in are no longer shown as an exit.
- Neue Route: Die schnellste der gefundenen Routen steht vorn, wenn du nichts vermeidest und keine andere Vorliebe eingestellt hast.
  EN: New route: the quickest of the routes found comes first, when you avoid nothing and have set no other preference.

### Fixed
- Mehr Blitzer: Auch Blitzer, die in OpenStreetMap nur als Verbund eingetragen sind, werden gefunden.
  EN: More speed cameras: ones mapped on OpenStreetMap only as a relation are found too.
- Streckenkontrollen werden auch erkannt, wenn nur der Straßenabschnitt eingetragen ist.
  EN: Average speed checks are also recognised when only the stretch of road is mapped.
- Die letzten Ziele lassen sich auch während der Fahrt ohne Route wieder aufklappen.
  EN: Recent places can be opened again while driving without a route.
- Android Auto: Der Tacho oben rechts verdeckt die Abbiegekarte nicht mehr. Ist zu wenig Platz, steht er unten links.
  EN: Android Auto: the speedometer at the top right no longer covers the turn card. When there's too little room, it goes bottom left.
- Startest du im Stand, zeigt der Pfeil in die Richtung, in der das Auto zuletzt dort angehalten hat.
  EN: When you start while standing still, the arrow points the way the car faced when it last stopped there.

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
