## Unreleased

### New
- Blitzer: Du kannst wählen, ob du 500 m oder 1 km vorher gewarnt wirst. Unter Einstellungen › Warnungen.
  EN: Speed cameras: choose to be warned 500 m or 1 km before one, in Settings › Alerts.
- Baustellen, Stau und Unfälle: Die App warnt etwa 2 km vorher und noch einmal kurz davor, sagt wie lang der Abschnitt ist und zeigt darin, wie viel noch übrig ist. Wie früh, stellst du unter Einstellungen › Warnungen ein.
  EN: Roadworks, jams and accidents: you're warned about 2 km before and again just before, told how long the stretch is, and shown how much is left once you're in it. Choose how early in Settings › Alerts.
- Tankstopp auf jeder Route: Steht „Tankstopp vorschlagen“ auf „Immer“, zeigt die Routenauswahl die günstigste Tankstelle am Weg, auch in Android Auto.
  EN: Fuel stop on every route: set Suggest a fuel stop to Always and the route screen shows the best-value station on the way, on Android Auto too.
- STOP-Schilder, Vorfahrt achten und Bodenschwellen: Neben dem nächsten auf der Route steht, wie weit es noch ist.
  EN: STOP signs, Give Way signs and speed bumps: the next one on your route shows how far away it is.
- Android Auto: Der Melden-Knopf bleibt sichtbar, wenn die anderen Knöpfe ausgeblendet werden. Braucht eine neuere Version von Android Auto, abschaltbar.
  EN: Android Auto: the Report button stays on screen when the other buttons fade. Needs a recent version of Android Auto; can be switched off.
- Der Straßenname unter deinem Pfeil kann weiß mit schwarzer Schrift sein statt blau.
  EN: The road name under your arrow can be white with black writing instead of blue.
- Routenauswahl: Vermeidet die Route Autobahnen, steht das jetzt da, mit einem Knopf, um sie wieder zu nutzen.
  EN: Route choice: it says when motorways are being avoided, with a button to use them again.

### Improved
- Android Auto: Abbiege- und Fahrtkarte sitzen jetzt standardmäßig links. Ändern kannst du das unter Einstellungen › Android Auto › Abbiegekarte.
  EN: Android Auto: the turn and trip cards are now on the left by default. Change it in Settings › Android Auto › Turn card.
- Die Routenlinie ist aus der Nähe nicht mehr breiter als die Straße und läuft glatter. Dein Auto wächst beim Heranzoomen mit der Straße mit.
  EN: The route line is no longer wider than the street close in, and runs smoother. Your car grows with the road when you zoom in.
- Eigene Orte dürfen jetzt Namen mit bis zu 60 Zeichen haben, bisher wurden sie nach 24 abgeschnitten.
  EN: Your own places can have names of up to 60 letters; they used to be cut at 24.
- Alle Größenregler haben 100 % jetzt in der Mitte.
  EN: Every size slider now has 100% in the middle.

### Fixed
- Lange Fahrten mit TomTom: Ansagen und Restweg laufen der Karte nicht mehr hinterher, nach 100 km waren es bis zu 300 m.
  EN: Long drives with TomTom: voice and distance left no longer fall behind the map, by up to 300 m after 100 km.
- Android Auto: Die Karte bleibt nach Einbruch der Dunkelheit nicht mehr im Tagesdesign hängen, und die Karten bleiben nach einer vollen Kreuzung nicht mehr klein.
  EN: Android Auto: the map no longer stays in day colours after dark, and the cards no longer stay small after a busy junction.
- Android Auto mit geteiltem Bildschirm: Karten, Tempo und Straßenname passen in ihren Teil des Bildschirms.
  EN: Android Auto split screen: the cards, speed and road name fit their part of the screen.
- E-Auto: Die Ladung bei Ankunft erscheint nur, wenn der Akkustand bekannt ist (Widget, Konto, Auto oder von dir eingestellt), nicht mehr aus angenommenen 80 %.
  EN: Electric cars: battery at arrival only shows when the level is known (widget, account, car or set by you), no longer from an assumed 80%.
- Start oder Ziel ändern: Die Tastatur öffnet sich erst, wenn du ins Suchfeld tippst, und verdeckt die gespeicherten Orte nicht mehr.
  EN: Changing start or destination: the keyboard only opens when you tap the search box, so it no longer covers your saved places.
- Ein Problem melden: Lange Berichte lassen sich wieder an GitHub senden.
  EN: Reporting a problem: long reports can be sent to GitHub again.
- Lastwagen und Schilderbrücken stehen nicht mehr als Häuser auf der Autobahn.
  EN: Lorries and overhead signs no longer stand on motorways as houses.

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
