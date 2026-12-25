## Unreleased

### New
- Karte für den Beifahrer: „Karte hier zeigen“ zeigt auf dem Handy jetzt wirklich eine Karte, während Android Auto läuft. Sie ist einfacher gezeichnet und braucht mehr Akku.
  EN: A map for your passenger: "Show the map here" now really shows a map on the phone while Android Auto is running. It is drawn more simply and uses more battery.

### Improved
- Deine Autos: Jedes Auto behält jetzt auch seine Anzeige in Android Auto, also Größen, Kartenpositionen sowie Tag und Nacht.
  EN: Your cars: each car now keeps its Android Auto display too: sizes, card positions, and day and night.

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
