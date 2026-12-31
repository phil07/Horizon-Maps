## Unreleased

### New
- Letzte Route: Deine letzte Route wartet zwei Tage lang mit allen Stopps unter der Suchleiste und startet mit einem Tipp.
  EN: Last route: the last route you drove waits under the search bar for two days, stops included, and starts in one tap.
- Route für später planen: neuer Knopf „Für später speichern“ auf der Routenseite und „Route planen“ unter „Gespeichert“.
  EN: Planning a route for later: a new "Save for later" button on the route page, and "Plan a route" under Saved.
- GPX-Strecke verlassen: Auf Wunsch zeigt die App den Weg zurück zur Strecke, statt eine neue Route zu suchen (Einstellungen, GPX-Strecken).
  EN: Leaving a GPX track: the app can show the way back to it instead of finding a new route (Settings, GPX tracks).
- Adresse eines Favoriten ändern: neu suchen, den Standort nehmen oder eine Nadel auf der Karte verschieben. Name und Schlagwort bleiben.
  EN: Change a favourite's address: search again, use where you are or move a pin on the map. Its name and tag stay.
- Höhe über dem Meer über dem Tacho, einschaltbar unter „Tempo & Limits“.
  EN: Your height above sea level above the speedometer, switched on in "Speed & limits".
- Straßennamen in Android Auto: alle, nur Hauptstraßen oder keine.
  EN: Street names on Android Auto: all, main roads only or none.
- Straßennummer neben dem weißen Abbiegepfeil auf der Karte.
  EN: The road's number beside the white turn arrow on the map.

### Improved
- Die Abbiegekarte sagt, wann das übernächste Abbiegen kommt, zum Beispiel „Dann links abbiegen in 100 m“.
  EN: The turn card says how far on the turn after comes, such as "Then turn left in 100 m".
- Bahnübergänge werden früher gemeldet, mit der Entfernung, bis du darüber bist.
  EN: Level crossings are warned of earlier, with the distance until you're over them.
- Kreisverkehre: Der Pfeil zeigt auch das Geradeausfahren und reicht bis zur Ausfahrt. Die Karte bleibt nah, bis du heraus bist.
  EN: Roundabouts: the arrow also shows going straight over and reaches the exit. The map stays close until you're off.
- Die Zurück-Taste schließt zuerst, was über der Karte offen ist. Auf einer Route fragt sie nach, bevor die App verschwindet.
  EN: The Back button first closes what is open over the map. On a route it asks before leaving the app.
- Geteilter Bildschirm in Android Auto: Die Abbiegekarte rückt nach oben, und der Pfeil steht in der Mitte.
  EN: Android Auto split screen: the turn card moves up, and your arrow is in the middle.
- Tempo oben rechts in Android Auto: „Melden“ steht jetzt darunter.
  EN: Speed at the top right on Android Auto: Report now sits under it.
- Geschätzte Tempolimits richten sich in rund 40 Ländern nach den dort üblichen Werten.
  EN: Estimated speed limits go by the usual ones of about 40 countries.
- GPX-Strecken werden genauer nachgefahren, und zusätzliche Stopps kommen in der richtigen Reihenfolge.
  EN: GPX tracks are followed more closely, and stops you add come in the right order.
- Dein eigenes 3D-Modell behält seine eigene Größe.
  EN: Your own 3D model keeps a size of its own.
- Blitzermeldungen aus Pusula Maps heißen nur noch „Blitzer“, und bekannte Blitzer werden nicht doppelt gemeldet.
  EN: Cameras reported in Pusula Maps are just called "Speed camera", and known ones aren't warned of twice.

### Fixed
- Absturz beim Start oder Suchen auf Android 9 und älter.
  EN: A crash on opening or searching on Android 9 and older.
- Karten von zwei Ländern an der Grenze: Die App nimmt die Karte des Landes, in dem du wirklich bist.
  EN: Downloaded maps near a border: the app uses the map of the country you're really in.
- TomTom-Suche: Bei zu schnellen Anfragen wartet die App kurz, statt den Schlüssel als falsch zu melden.
  EN: TomTom search: when asked too quickly the app waits a moment instead of calling your key wrong.
- Beim Vorbeifahren an einer Ausfahrt zoomt die Karte nicht mehr hinein.
  EN: The map no longer zooms in as you drive past an exit.
- Der Straßenname wechselt an der richtigen Stelle, Ampeln stehen je Kreuzung nur einmal, und runde Tanks haben keine Fenster mehr.
  EN: Street names change where they should, there's one traffic light per junction, and round tanks have no windows.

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
