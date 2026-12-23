## Unreleased

### New
- Parkuhr: Auf der Ankunftskarte wählst du 30 Minuten oder 1 bis 3 Stunden, auch in Android Auto. Eine Benachrichtigung zählt herunter, und etwa 10 Minuten vor dem Ende kommt eine Erinnerung mit dem Fußweg zum Auto. Sie übersteht auch einen Neustart des Handys.
  EN: Parking timer: choose 30 minutes or 1 to 3 hours on the arrival card, in Android Auto too. A notification counts down, and about 10 minutes before the end comes a reminder with the walk back to the car. It also survives a restart of the phone.
- Mehrere Autos (Einstellungen > Routen und Fahrzeug > Deine Autos): Jedes behält Kraftstoff, Maße, Elektroauto-Daten, Akku-Widget und die gelernten Verbrauchswerte für sich. Autos aus der früheren Version werden übernommen.
  EN: Several cars (Settings > Routes & vehicle > Your cars): each keeps its own fuel, size, electric car data, battery widget and learned consumption. Cars from the earlier version are carried over.
- Auf Wunsch erkennt die App dein Auto über Bluetooth und stellt es von selbst ein. Beim Trennen merkt sie sich, wo du geparkt hast. Ab Android 12 brauchst du dafür die Bluetooth-Erlaubnis, die der Schalter in den Einstellungen abfragt.
  EN: If you like, the app recognises your car by Bluetooth and switches to it by itself. When it disconnects, the app remembers where you parked. From Android 12 this needs the Bluetooth permission, which the switch in Settings asks for.
- Fahrtenbuch als PDF oder Tabelle (CSV) senden, mit dienstlichen und privaten Fahrten (Einstellungen > Orte und Fahrten).
  EN: Send the trip log as a PDF or a table (CSV), with business and private trips (Settings > Places & trips).

### Fixed
- Anders als in der früheren Version: Beim Wechsel des Autos bleiben keine Werte des vorigen übrig, und der Akkustand aus Widget oder Hersteller-Konto gilt nur für das Auto, zu dem er gehört.
  EN: Unlike in the earlier version, switching cars leaves nothing of the previous one behind, and the battery level from the widget or the maker's account only counts for the car it belongs to.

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
