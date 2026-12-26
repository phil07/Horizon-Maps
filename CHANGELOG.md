## Unreleased

### New
- Gesperrte Straßen sind auf der Verkehrskarte jetzt schwarz-weiß gestrichelt, mit einem Einfahrt-verboten-Schild. Bisher sahen sie aus wie stehender Verkehr.
  EN: Closed roads on the traffic map are now dashed black and white, with a no-entry sign. They used to look like standing traffic.
- Kommende Tempolimits lassen sich am Tacho ausblenden, die Schilder auf der Route bleiben: Einstellungen › Tempolimits › Auch am Tacho anzeigen.
  EN: Coming speed limits can be hidden by the speedometer while the signs on the route stay: Settings › Speed limits › Show them by the speedometer too.

### Improved
- Abbiegekarte: Ausfahrtnummer und Ziele stehen jetzt auch da, wenn die Ausfahrt noch weit weg ist.
  EN: Turn card: the exit number and where it goes now show while the exit is still far off too.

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
