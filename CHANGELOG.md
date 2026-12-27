## Unreleased

### New
- Eigene Blitzer und jetzt auch Messabschnitte: beim Vorbeifahren über „Melden“ oder durch Tippen auf die Karte eintragen, mit überwachter Seite und Tempolimit. Deine bisher eingetragenen Blitzer bleiben erhalten. Einstellungen › Warnungen › Meine Blitzer und Zonen.
  EN: Your own speed cameras and now speed-check zones too: add them with Report as you pass, or by tapping the map, with the side they watch and their limit. Cameras you added before are kept. Settings › Alerts › My cameras and zones.
- Ein echter Himmel: Ab etwa 70° Neigung siehst du blauen Himmel und Wolken passend zum Wetter, auch abends und nachts.
  EN: A real sky: tilt the map to about 70° or more to see blue sky and clouds that match the weather, in the evening and at night too.
- Die Karte lässt sich bis 80° neigen (bisher 65°), und der Abstand hinter dem Auto ist einstellbar, auch in Android Auto.
  EN: The map can be tilted up to 80° (65° before), and the distance behind the car can be set, on Android Auto too.

### Improved
- Der Fahrtbalken ist wieder blau und zeigt Blitzer, Baustellen, Raststätten und das Ziel als kleine Symbole.
  EN: The route bar is blue again and shows cameras, roadworks, services and the finish as small signs.
- Hausnummern in der Kartenmitte auch bei geneigter Karte, wenn du nah heranzoomst und keine Route läuft.
  EN: House numbers near the middle of a tilted map too, close in with no route.
- Auf großen Bildschirmen im Auto sind Texte, Karten und Knöpfe automatisch größer. Fenster überdecken sich nicht mehr.
  EN: On large head units, text, cards and buttons are sized up automatically. Panels no longer overlap.
- Android Auto: Die Knöpfe der Fahrtkarte bleiben in einer Zeile, und Wörter werden auf kleinen Bildschirmen nicht mehr abgeschnitten.
  EN: Android Auto: the trip card's buttons stay on one line, and words are no longer cut short on small screens.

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
