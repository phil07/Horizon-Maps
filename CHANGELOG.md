## Unreleased

### New
- Ladestopp tauschen: Tippe auf einen geplanten Ladestopp und wähle eine andere Säule, mit Zeit, Preis und freien Plätzen. Das geht auch in Android Auto.
  EN: Change a charging stop: tap a planned one and pick another charger, with its time, price and free points. In Android Auto too.
- Ein Ladestopp, den du selbst aussuchst, bleibt auf der Route und zählt beim Akku mit.
  EN: A charger you choose yourself stays on the route and counts for the battery.
- Kurz vor einem Ladestopp prüft die App, ob etwas frei ist, und plant sonst neu.
  EN: Shortly before a charging stop the app checks whether anything is free, and plans again if not.
- Meldung am Ladestopp, wenn genug geladen ist, und kurz bevor eine Blockiergebühr beginnt.
  EN: A note at the charging stop when it's charged enough, and shortly before a blocking fee starts.
- „Am Ziel übrig“ gibt es jetzt auch in Prozent, nur für diese Fahrt.
  EN: "Left on arrival" can now be set in percent, for this trip only.

### Improved
- Ladestopps werden jetzt für die schnellste Ankunft geplant, oft mit mehreren kurzen statt einem langen Stopp. Wie bisher möglichst wenige Stopps: Einstellungen > Tanken und Laden > Wenige Ladestopps.
  EN: Charging stops are now planned for the quickest arrival, often several short ones instead of a long one. For as few as possible, as before: Settings > Fuel & charging > Few charging stops.
- Große Ladeparks werden einzelnen Säulen vorgezogen.
  EN: Big charging sites are preferred to single pillars.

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
