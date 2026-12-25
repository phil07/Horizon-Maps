## Unreleased

### New
- Mehr 3D-Gebäude: Wo in OpenStreetMap Häuser fehlen, vor allem auf dem Land, zeigt die Karte zusätzliche Gebäude aus Luftbildern.
  EN: More 3D buildings: where OpenStreetMap has no houses, mostly in the countryside, the map shows extra ones traced from aerial photos.
- Jahreszeiten auf der Karte: Schnee, Lichter und Geschenke zu Weihnachten, Eier zu Ostern, Kürbisse an Halloween, buntes Laub und Blüten. Im Dezember fliegt nachts manchmal der Weihnachtsmann vorbei. Ausschalten unter Einstellungen > 3D und Licht.
  EN: Seasons on the map: snow, lights and presents at Christmas, eggs at Easter, pumpkins at Halloween, autumn leaves and blossom. In December Santa sometimes flies past at night. Switch it off in Settings > 3D & light.
- Sperrungen und Baustellen ohne TomTom-Schlüssel jetzt auch in Luxemburg, Neuseeland, Westaustralien, Teilen Kanadas und vielen US-Bundesstaaten.
  EN: Closures and roadworks with no TomTom key now also in Luxembourg, New Zealand, Western Australia, parts of Canada and many US states.

### Improved
- Schnellere Tempolimits: Sie kommen jetzt aus kleinen Dateien für die Straßen um dich herum, auch ohne heruntergeladene Karte. Das Schild wechselt früher. Limits, die nur zu bestimmten Zeiten gelten, bleiben erhalten.
  EN: Quicker speed limits: they now come from small files for the roads around you, also with no downloaded map. The sign changes sooner. Limits that only apply at certain times are kept.
- Glattere Fahrspuren: Spuren laufen sauber weiter, wo sich Straßen teilen, verbinden oder breiter werden. Routenlinie und grüne Spur liegen genau darauf.
  EN: Smoother lanes: lanes run on cleanly where roads part, join or widen, and the route line and green lane sit right on them.

### Fixed
- Spurhinweis: Eine Spur, die gleich endet, wird nicht mehr für eine Ausfahrt auf der anderen Seite angezeigt.
  EN: Lane advice: a lane about to end is no longer shown for an exit on the other side.
- Offline-Routen aus neu gebauten Karten schlagen nicht mehr mit einer unverständlichen Meldung fehl.
  EN: Offline routes from newly made maps no longer fail with a message nobody understands.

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
