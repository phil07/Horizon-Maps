## Unreleased

### New
- Route planen: Startest du die Planung von einer anderen Adresse aus, wählst du jetzt Tag und Uhrzeit und wirst zur Abfahrt erinnert, auch wenn die App geschlossen ist. Du kannst beliebig viele Fahrten planen oder eine Route ohne Zeit speichern. Mit Demo-Route kannst du sie vorher abspielen.
  EN: Schedule a route: when you plan from another address, you can now pick a day and time and are reminded when it's time to leave, even with the app closed. Plan as many trips as you like, or save one without a time. Demo route plays it through first.

### Improved
- Ankunft um: Tag und Uhrzeit wählst du jetzt durch Wischen, und mehrere Fahrten können gleichzeitig geplant sein. Die nächste steht direkt unter der Suchleiste.
  EN: Arrive by: pick the day and time by swiping, and plan several trips at once. The next one shows right under the search bar.

### Fixed
- Routenlinie: Der gefahrene Teil ist von Anfang an grau, und an den weißen Abbiegepfeilen blitzt in Kurven kein Blau mehr hervor.
  EN: Route line: the part you've driven is grey from its very start, and no blue shows inside the bend of the white turn arrows.
- Android Auto: Die Frage zum Teilen deiner Meldungen wird auf kleinen Displays nicht mehr von der Ankunftskarte verdeckt.
  EN: Android Auto: on small screens the arrival card no longer covers the question about sharing your reports.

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
