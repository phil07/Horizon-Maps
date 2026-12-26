## Unreleased

### Improved
- Das passende Kartengebiet ist leichter zu finden: Die Suche nach einer Insel oder einem kleinen Land (Curaçao, Aruba, Barbados, Katar, Hongkong …) zeigt jetzt das größere Gebiet, in dem es enthalten ist. Ländernamen gehen auch auf Deutsch.
  EN: Easier to find the area to download: searching for an island or small country (Curaçao, Aruba, Barbados, Qatar, Hong Kong...) now shows the bigger area that has it, and country names can be typed in your own language.

### Fixed
- Schatten von Gebäuden verdunkeln in engen Straßen nicht mehr die Routenlinie.
  EN: Building shadows no longer darken the route line in narrow streets.
- Auf der Abbiegekarte wechseln Entfernung und Einheit jetzt gemeinsam, es steht nicht mehr kurz eine falsche Kombination da.
  EN: On the turn card the distance and its unit now change together, so a wrong pair no longer shows for a moment.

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
