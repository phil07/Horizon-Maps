## Unreleased

### New
- Pfeile in Einbahnstraßen auf der Karte, sobald du nah genug heranzoomst.
  EN: Arrows along one-way streets on the map, once you're zoomed in far enough.
- Wechselt das Tempolimit kurz hintereinander, siehst du bis zu drei kommende Limits mit ihrer Entfernung.
  EN: Where the speed limit changes several times in a row, you see up to three limits ahead with their distances.
- Die Nummer der Autobahnausfahrt kommt aus OpenStreetMap, wenn die Route sie nicht mitbringt.
  EN: The number of a motorway exit comes from OpenStreetMap when the route doesn't have it.

### Improved
- Die Gefahrenleiste richtet sich nach deinem Tempo: 1 km in der Stadt, 2 km auf der Landstraße, 3 km auf der Autobahn. Dicht stehende gleiche Symbole werden zusammengefasst.
  EN: The hazard strip follows your speed: 1 km in town, 2 km on country roads, 3 km on the motorway. The same symbols close together are shown as one.
- Elektroautos: Die Akkuschätzung kennt Berge genauer, und auf schon einmal geplanten Strecken auch offline.
  EN: Electric cars: the battery estimate knows hills in more detail, and offline too on roads you have had a route on before.

### Fixed
- „Suche als Knopf“: Zuhause, Arbeit und deine Orte bleiben jetzt stehen. Die Tastatur kommt erst, wenn du ins Suchfeld tippst.
  EN: "Search as a button": Home, Work and your places now stay in view. The keyboard only comes up when you tap the search bar.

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
