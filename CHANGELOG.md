## Unreleased

### New
- Maut in Italien: Auf den Routenkarten steht jetzt, was die Autobahnen für ein Auto ungefähr kosten. Ist nur ein Teil bekannt, steht dort „über“ dem Betrag.
  EN: Tolls in Italy: the route cards now show about what the motorways cost for a car. Where only part is known, the card says "over" that amount.
- Musik bei Warnungen nicht leiser: Unter „Ton und Sprache“ lässt sich „Musik für Hinweise leiser stellen“ ausschalten. Abbiegeansagen machen die Musik weiterhin leiser.
  EN: Music at full volume during alerts: switch off "Lower the music for alerts" under Sound & voice. Spoken directions still lower it.
- Blitzer-Einblendung bis zum Blitzer: Auf Wunsch bleibt sie stehen, bis du vorbei bist, statt nach ein paar Sekunden zu verschwinden.
  EN: Camera pop-up until you're past: it can now stay until you pass the camera instead of going after a few seconds.
- Für Auto-Launcher: Die Navigations-Benachrichtigung enthält jetzt auch das Tempolimit.
  EN: For car launchers: the navigation notification now carries the speed limit too.

### Improved
- Tankstellen, Ladesäulen und Parkplätze haben auf der Karte deutlich größere Symbole, andere Orte etwas größere.
  EN: Petrol stations, chargers and car parks have clearly bigger icons on the map, other places slightly bigger ones.
- Satellitenansicht: Straßen- und Ortsnamen sind weiß mit dunklem Rand und damit besser lesbar.
  EN: Satellite view: street and town names are white with a dark edge, so they're easier to read.
- Zebrastreifen auf deiner Route liegen jetzt über der Routenlinie.
  EN: Pedestrian crossings on your route are now drawn over the route line.
- Stopp- und Vorfahrt-gewähren-Schilder erscheinen erst ab etwa 800 m davor, nicht mehr auf der ganzen Strecke.
  EN: STOP and Give Way signs show from about 800 m before them, not along the whole route.
- GPX-Dateien: Auf der Karte der Strecke steht zu jedem Wegpunkt, wie weit er entfernt liegt.
  EN: GPX files: the track's card lists each waypoint with how far along it is.
- Niederländisch: klarere Texte.
  EN: Dutch: clearer wording.

### Fixed
- Offline-Routen in Orte knapp hinter einer Grenze führen jetzt bis ans Ziel, wenn beide Gebiete geladen sind.
  EN: Offline routes to towns just over a border now go all the way, with both areas downloaded.
- Eine offline geplante Route bekommt jetzt Live-Verkehr, sobald wieder Empfang da ist.
  EN: A route planned offline now gets live traffic once there's signal again.
- Straßenname unter dem Pfeil: Stadtstraßen mit Nummer zeigen jetzt ihren Namen, und er erscheint auch ohne Route und ohne Empfang.
  EN: Road name under your arrow: city streets with a number now show their name, also without a route or signal.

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
