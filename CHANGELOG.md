## Unreleased

### New
- Blitzer-Dateien aus anderen Navis laden: TomTom (OV2), iGO (speedcam.txt), Garmin (CSV, ASC), GPX und KML, auch mehrere auf einmal oder als ZIP. Du findest es in den Einstellungen unter „Warnungen“. Die Dateien bleiben auf deinem Gerät.
  EN: Load speed camera files from other navigators: TomTom (OV2), iGO (speedcam.txt), Garmin (CSV, ASC), GPX and KML, several at once or in a ZIP. It's in Settings under Alerts. The files stay on your device.
- Blitzer aus diesen Dateien stehen auf der Karte und warnen mit Art und Tempolimit, wenn die Datei beides enthält. Wo Blitzerwarnungen verboten sind, bleiben sie aus.
  EN: Cameras from these files are on the map and warn with their kind and limit where the file has them. They stay off where camera warnings are banned.

### Improved
- Zuhause und Arbeit zeigen auch ohne TomTom-Schlüssel oder Empfang die Fahrzeit, wenn die Straßen dorthin auf dem Gerät sind. Auf schwächeren Geräten nur mit Schlüssel.
  EN: Home and Work show the drive time without a TomTom key or signal too, when the roads there are on the device. On weaker devices only with a key.

### Fixed
- Symbole für Baustellen und Sperrungen in der Umgebung bleiben auf der Karte, wenn eine Route endet.
  EN: Icons for roadworks and closures around you stay on the map when a route ends.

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
