## Unreleased

### New
- Suche nach der Art eines Ortes mit Punkten auf der Karte: Tippe zum Beispiel „Apotheke“ oder „Fitnessstudio in der Nähe“ ein und bestätige mit der Lupe auf der Tastatur, oder sage es. Die nächsten Treffer erscheinen als nummerierte Punkte auf der Karte und als Liste. Auf einer Route wird die Strecke vor dir abgesucht, mit „in der Nähe“ rund um dich.
  EN: Search by kind of place with pins on the map: type "pharmacy" or "gym near me", for example, and press search on the keyboard, or say it. The nearest places show as numbered pins on the map and as a list. On a route it looks along the road ahead, or around you with "near me".
- Mehr als 30 neue Arten von Orten in der Suche, darunter Fitnessstudio, Park, Zoo, Museum, Möbelhaus, Tierarzt, Rathaus, Autovermietung, Campingplatz, Bahnhof, Flughafen und Trinkwasser.
  EN: More than 30 new kinds of place in the search, including gym, park, zoo, museum, furniture shop, vet, town hall, car rental, campsite, railway station, airport and drinking water.

### Improved
- „Stopp hinzufügen“ versteht jetzt auch Arten von Orten und findet sie ohne TomTom-Schlüssel entlang der Route.
  EN: "Add a stop" now understands kinds of place too, and finds them along the route without a TomTom key.

### Fixed
- In großen Städten konnten bei der Suche ohne TomTom-Schlüssel die nächstgelegenen Treffer fehlen.
  EN: In big cities, the closest places could be missing from the search without a TomTom key.
- Hochkant auf einer Route verdeckten die Kartentasten den Schließen-Knopf und „Hinzufügen“ in der Liste gefundener Orte.
  EN: Upright on a route, the map buttons covered the close button and "Add" in the list of places found.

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
