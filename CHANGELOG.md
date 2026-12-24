## Unreleased

### New
- Umweltzonen in vielen weiteren Ländern: Die Routenauswahl und die Warnung vor der Einfahrt kennen jetzt gut 160 Zonen, auch in Frankreich, Spanien, Italien, Belgien und den Niederlanden. „Umweltzonen meiden“ gilt dort ebenfalls. Die deutschen Zonen kommen aus derselben Liste und laden zuverlässiger.
  EN: Low emission zones in many more countries: the route choice and the warning before you drive in now know about 160 zones, in France, Spain, Italy, Belgium and the Netherlands too. Avoiding zones works there as well. The German ones come from the same list and load more reliably.
- Finnland und Frankreich: Sperrungen, Baustellen, Unfälle und Pannen ohne TomTom-Schlüssel, in Frankreich nur auf Autobahnen und Hauptstraßen.
  EN: Finland and France: closures, roadworks, crashes and broken-down vehicles with no TomTom key, in France on motorways and main roads only.

### Fixed
- Fehlende Straßen bei schwachem Empfang: Kommt ein Kartenteil nicht an, nimmt die App ihn jetzt aus deiner heruntergeladenen Karte.
  EN: Roads missing with a weak signal: when a piece of the map does not arrive, the app now takes it from your downloaded area.
- Falscher Spurhinweis: Liegen die richtigen Spuren nicht nebeneinander, steht unter dem Bild nicht mehr „Die linken 3 Spuren benutzen“.
  EN: Wrong lane advice: when the right lanes aren't next to each other, the text under the picture no longer says "Use the left three lanes".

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
