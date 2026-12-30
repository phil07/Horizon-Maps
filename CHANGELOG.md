## Unreleased

### New
- Deine Fahrt: Start, Zwischenstopps und Ziel stehen in einer Liste. Stopps lassen sich ziehen, ändern, zum Ziel machen oder in die beste Reihenfolge bringen. Du siehst erst die neuen Zeiten, die Route ändert sich mit „Route übernehmen“.
  EN: Your trip: start, stops and destination are in one list. Drag stops, change them, make one the destination or put them in the best order. You see the new times first, and the route changes with Apply route.
- Meldung auf der Karte antippen: Du siehst, was es ist, von wem es kommt und wie weit es weg ist. Meldungen anderer Fahrer kannst du bestätigen oder als weg melden, amtliche für einen Tag ausblenden.
  EN: Tap a report on the map: see what it is, who it's from and how far away. Say whether another driver's is still there or gone, or hide an official one for a day.

### Improved
- Routenauswahl auf dem Handy: Start und Ziel stehen oben, die Routen nebeneinander unten. So bleibt viel mehr von der Karte sichtbar.
  EN: Route choice on phones held upright: the start and destination are at the top and the routes side by side, so much more of the map shows.
- Android Auto: Ohne Route klappt die Suche während der Fahrt zu einem kleinen Knopf zusammen und kommt beim Parken zurück (abschaltbar). Lange Straßennamen dürfen zwei Zeilen haben. Stopps ändern geht nur noch im Stand.
  EN: Android Auto: with no route, the search folds to a small button while you drive and comes back when you park (can be switched off). Long road names can take two lines. Stops can only be changed while standing.
- Fahrspuren: auf schnellen Straßen führt die Linie früher auf die richtige Spur und achtet auf die nächste Abbiegung danach.
  EN: Lanes: on fast roads the line moves over to the right lane earlier, and it looks at the turn after the next.
- Gespeicherte Orte zeigen in der Liste die Fahrzeit, auch ohne TomTom-Schlüssel, wenn die Straßen auf dem Gerät sind.
  EN: Saved places show the drive time in the list, also without a TomTom key when the roads are on the device.

### Fixed
- Bei der Ankunft sagt die App bei Hausadressen wieder, auf welcher Seite das Ziel liegt.
  EN: On arriving at a house address the app says again which side it is on.
- Ein veraltetes Tempolimit verschwindet früher, wenn für die neue Straße keines gefunden wird.
  EN: An out-of-date speed limit goes sooner when none is found for the new road.
- Kompass: Hast du die Karte verschoben und gedreht, dreht er sie an Ort und Stelle nach Norden, statt zu dir zurückzuspringen.
  EN: Compass: with the map moved and turned, it turns north up where you are looking instead of jumping back to you.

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
