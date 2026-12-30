## Unreleased

### New
- Genaue Stelle merken: Ist eine gespeicherte Adresse nur ungefähr bekannt, bietet die Ankunftskarte an, die Stelle zu speichern, an der du angehalten hast.
  EN: Save the exact spot: when a saved address is only known roughly, the arrival card offers to save the place where you stopped.
- Suche mit Hausnummer und britischer Postleitzahl, etwa „12 SO17 1BJ“.
  EN: Search with a house number and a UK postcode, such as "12 SO17 1BJ".

### Improved
- Lange Offline-Fahrten: Auch über 150 km gibt es jetzt andere Routen zur Auswahl.
  EN: Long offline trips: there are now other routes to choose from over 150 km too.
- Suche ohne Schlüssel: Straßen, die ein paar Kilometer entfernt sind, werden gefunden, und nahe stehen vor weit entfernten.
  EN: Search without a key: roads a few kilometres away are found, and close ones come before those far away.
- Fahrtkarte: Statt „Kein Live-Verkehr“ steht dort „Kein Empfang“, und nur, wenn wirklich keine Verbindung da ist.
  EN: Trip card: it now says "No signal" instead of "No live traffic", and only when there really is no connection.

### Fixed
- Abschnittskontrollen fehlten manchmal. Sie kommen jetzt aus einer eigenen Liste für die ganze Welt und sind auch ohne Empfang da.
  EN: Average speed checks were sometimes missing. They now come from the app's own list for the whole world, also without signal.
- Offline-Routen über eine Grenze nehmen jetzt die Hauptstraße statt eines Bergwegs.
  EN: Offline routes over a border now take the main road instead of a mountain track.
- Ein seltener Absturz beim Start ist behoben.
  EN: Fixed a rare crash on start.
- Ankunftskarte: Strecke, Fahrzeit und Schnitt stehen jetzt auf Deutsch da.
  EN: Arrival card: distance, time and average are now in German in the German app.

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
