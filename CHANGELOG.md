## Unreleased

### New
- Wohnmobil über 3,5 t: Die Route zeigt, womit du im Ausland Maut zahlst, zum Beispiel GO-Box in Österreich oder Schwerverkehrsabgabe in der Schweiz. Vor der Grenze kommt ein Hinweis.
  EN: Motorhomes over 3.5 t: the route shows how you pay tolls abroad, such as the GO-Box in Austria or the heavy vehicle charge in Switzerland, with a note before the border.
- Warnung vor starkem Seitenwind für Wohnmobil, Gespann, Lkw und Motorrad.
  EN: Warning of strong side wind for motorhomes, trailers, lorries and motorcycles.
- Lkw: Hinweis auf Sonntags-, Feiertags- und Ferienfahrverbote in Deutschland und eine Lenkzeit-Uhr, die rechtzeitig an die Pause erinnert.
  EN: Lorries: a note about Sunday, holiday and summer driving bans in Germany, and a driving time clock that reminds you of the break in time.
- Lkw: ungefähre Zahl freier Stellplätze an deutschen Autobahnen, wenn du das einschaltest (Einstellungen > Routen und Fahrzeug).
  EN: Lorries: about how many bays are free at German motorways, when you switch it on (Settings > Routes & vehicle).
- Motorrad: Warnung vor Straßen, die gerade für Motorräder gesperrt sind.
  EN: Motorcycles: a warning about roads closed to motorcycles at the moment.
- Parkhäuser zeigen ihre Höhe, wo sie bekannt ist. Zu niedrige stehen für Wohnmobil, Gespann und Lkw hinten in der Liste.
  EN: Car parks show their height, where it's known. For motorhomes, trailers and lorries, those that are too low come last.

### Improved
- Stellplätze: mehr Angaben wie Platzzahl, Wasser, Dusche, WC, Hunde und Höchstdauer.
  EN: Pitches: more details, such as the number of pitches, water, showers, toilets, dogs and the longest stay.

### Fixed
- Tempolimits mit Wochentagen, Feiertagen und Uhrzeiten zusammen werden jetzt richtig gelesen.
  EN: Speed limits that combine weekdays, holidays and times are now read correctly.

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
