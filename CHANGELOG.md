## Unreleased

### New
- Baustellen, Sperrungen und Meldungen auch in Baden-Württemberg abseits der Autobahn und in Flandern.
  EN: Roadworks, closures and incidents in Baden-Württemberg away from the motorways too, and in Flanders.
- Niederlande: Hinweis, wenn eine Brücke auf deiner Route bei der Ankunft wahrscheinlich für Schiffe offen ist.
  EN: Netherlands: a note when a bridge on your route is likely to be open for ships as you get there.
- Kurzer Hinweis vor Unfallschwerpunkten in Deutschland. Abschalten kannst du ihn unter Einstellungen > Warnungen.
  EN: A short note before accident black spots in Germany. You can switch it off in Settings > Alerts.
- Webcams an der Brennerautobahn (A22) in der Routenauswahl, solange du stehst.
  EN: Webcams on the Brenner motorway (A22) on the route choice, while you're standing.

### Improved
- Schulferien werden berücksichtigt: keine Schulwarnungen in den Ferien, und Tempolimits mit dem Zusatz „außer in den Schulferien“ stimmen jetzt.
  EN: School holidays are taken into account: no school warnings while they're on, and speed limits "except in the school holidays" are now right.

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
