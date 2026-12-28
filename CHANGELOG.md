## Unreleased

### New
- Runde Autodisplays in Android Auto (zum Beispiel im Mini): Karten, Tempo und dein Pfeil bleiben im Kreis. Von Hand wählbar unter Einstellungen › Android Auto › Rundes Display.
  EN: Round car screens in Android Auto (a Mini's, for example): the cards, the speed and your arrow stay inside the circle. Settings › Android Auto › Round screen turns it on or off by hand.
- Google-Play-Version in Android Auto: Suchleiste auf der Karte, und Einstellungen, Meldungen und Orte öffnen neben der Karte statt darüber (mit einem neueren Android Auto).
  EN: Google Play version in Android Auto: a search bar on the map, and settings, reports and places open beside the map instead of over it (on a recent Android Auto).

### Improved
- Google-Play-Version in Android Auto: Notruf, Tempolimit melden, Ankunft teilen und Ladestopps liegen ebenfalls neben der Karte.
  EN: Google Play version in Android Auto: emergency, reporting the speed limit, sharing your arrival and charging stops are beside the map too.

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
