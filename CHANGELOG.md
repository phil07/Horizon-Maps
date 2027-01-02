## Unreleased

### New
- Weniger reden: nur noch eine kurze Ansage je Abbiegung, auf der Autobahn zwei, ohne Straßennamen und Zusatzhinweise. Immer oder nur, solange Musik oder ein Podcast läuft. Blitzer, Gefahren, Sperrungen und neue Routen werden weiter angesagt. Zu finden in den Einstellungen unter „Ton und Sprache“, ab Werk aus.
  EN: Fewer words: just one short direction for a turn, two on a motorway, without road names and extra notes. Always, or only while music or a podcast plays. Speed cameras, hazards, closures and new routes are still announced. In the settings under "Sound & voice", off to begin with.
- Geschlossen bei Ankunft: Die Routenauswahl zeigt, wenn dein Ziel bei der Ankunft schon zu hat oder weniger als 30 Minuten später schließt, am Handy und in Android Auto. Unterwegs kommt ein Hinweis, falls es erst durch eine Verspätung so kommt. Für Orte mit bekannten Öffnungszeiten.
  EN: Closed when you arrive: the route choice says when your destination has closed by the time you arrive or closes less than 30 minutes later, on the phone and in Android Auto. A note comes up on the way if a delay makes it so. For places whose opening hours are known.

### Improved
- Vorbereitet auf das neue Android Auto: Der Tacho bleibt neben der schwebenden Musikkarte und rückt nicht mehr nach innen, wenn sie weggeschoben ist.
  EN: Ready for the new Android Auto: the speedometer stays beside the floating music card and no longer moves inwards when that is put away.
- Öffnungszeiten mit Angaben zu Feiertagen werden öfter richtig gelesen.
  EN: Opening hours that mention public holidays are read correctly more often.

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
