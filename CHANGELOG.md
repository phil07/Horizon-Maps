## Unreleased

### New
- Automatisch umleiten: Ab 5 Minuten Ersparnis wechselt die App mit Ansage auf die schnellere Route. „Alte Route“ macht es rückgängig, und eine selbst gewählte Route bleibt. Einstellbar oder abschaltbar.
  EN: Automatic rerouting: from 5 minutes saved, the app switches to the faster route and says so. "Old route" undoes it, and a route you picked yourself is kept. Adjustable, and can be switched off.
- Die Ansagestimme lässt sich auswählen, mit Probe beim Antippen. Automatisch nimmt die beste installierte Stimme.
  EN: You can choose the voice for spoken directions and hear a sample. Automatic takes the best voice installed.
- Benziner und Diesel: Reicht der Tank nur noch für unter 80 km, warnt die App und nennt die nächste Tankstelle. Das geht bei Autos, die den Füllstand über Android Auto melden.
  EN: Petrol and diesel: when the tank has under 80 km left, the app warns you and names the nearest station. This works in cars that report their fuel level over Android Auto.
- Kreisverkehre: Die Turn-Karte zeigt die Ausfahrt in der Richtung, in der sie wirklich liegt, dazu die übrigen Straßen am Kreisel.
  EN: Roundabouts: the turn card shows the exit in its real direction, along with the other roads off the roundabout.
- Mehr Sprachbefehle auf Deutsch, zum Beispiel „Zwischenstopp in Mannheim“, „Wo steht mein Auto?“, „Satellitenkarte an“ oder „Wie schnell darf ich hier fahren?“.
  EN: More voice commands in German, plus new ones in English such as "add a stop at…", "where is my car", "satellite on" and "speed limit".
- Schlagwörter für Favoriten, zum Beispiel „Kunden“ oder „Urlaub“, zum Filtern der Liste.
  EN: Tags for favourites, such as "Customers" or "Holiday", to filter the list.
- Eigene Akzentfarbe, und die Karte lässt sich für Tag und Nacht heller oder dunkler stellen.
  EN: Your own accent colour, and the map can be made lighter or darker for day and night.
- Die 3D-Fahnen am Ziel wehen im Wind, sobald sie nah genug sind.
  EN: The 3D flags at your destination wave in the wind once they are close.

### Improved
- Tanken & Laden ist aufgeräumt: Doppelte Einstellungen sind zusammengelegt, und deine Ladeanbieter stehen nur noch an einer Stelle. Deine bisherige Auswahl bleibt erhalten.
  EN: Fuel & charging is tidied up: duplicate settings are merged and your charging networks are in one place. Your choices are kept.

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
