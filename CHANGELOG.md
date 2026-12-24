## Unreleased

### New
- Acht neue 3D-Autos für deine Position: Supersportwagen, Cabrio, Stadtauto, Geländewagen, Wohnmobil, Taxi, Lkw und Rennwagen, in jeder Farbe. Die Bilder in der Auswahl zeigen die Autos jetzt in 3D.
  EN: Eight new 3D cars for your place on the map: supercar, convertible, city car, off-roader, camper van, taxi, lorry and racing car, in any colour. The pictures for choosing a car now show it in 3D.
- Sechs neue Kartendesigns: Schwarz & Gold, Synthwave, Blaupause, Kirschblüte, Carbon & Eis und Polarlicht, jeweils für Tag und Nacht und mit eigener Routenfarbe. Alle bisherigen Designs bleiben.
  EN: Six new map themes: Black & Gold, Synthwave, Blueprint, Cherry Blossom, Carbon & Ice and Aurora, each for day and night with its own route colour. All the earlier themes stay.
- Zwischenstopps im Fahrtbalken: Sie erscheinen als nummerierte Punkte, wie auf der Karte.
  EN: Stops on the progress bar: they show as numbered discs, as on the map.

### Improved
- Flüssiger auf Autoradios, wenn die Karte beim Fahren weit herausgezoomt ist und wenn die Routenübersicht aufgeht. Der Flug entlang einer neuen Route ist dort zu Beginn aus und lässt sich in den Einstellungen einschalten.
  EN: Smoother on head units with the map zoomed far out while driving, and when the route overview opens. The fly-through along a new route starts off there and can be switched on in Settings.
- Suche in Offline-Karten: Kleine Tippfehler stören nicht mehr. Fehlt eine Hausnummer, wird sie aus den Nachbarn geschätzt und mit „Ungefähr“ markiert.
  EN: Search in offline maps: small typing slips no longer matter. A missing house number is worked out from its neighbours and marked "Approximate".
- Offline-Karten aktualisieren sich sicherer: Eine neue Karte lädt erst von selbst, wenn sie vollständig bereitsteht und genug Platz ist. Über einen Handy-Hotspot fragt die App vorher.
  EN: Safer updates of offline maps: a new map downloads by itself only once all of it is online and there is room for it. On a phone's hotspot the app asks first.

### Fixed
- Dein Pfeil bleibt ohne Route auf der Straße, auch weit herausgezoomt, und folgt Kurven gleichmäßig.
  EN: Your arrow stays on the road with no route, also zoomed far out, and follows bends smoothly.
- Route ohne TomTom-Schlüssel und ohne Offline-Karte: Das Eingabefeld für den Schlüssel öffnet sich jetzt direkt.
  EN: A route with no TomTom key and no offline map: the box for the key now opens straight away.
- „Offline“ steht nicht mehr an Suchergebnissen, wenn du verbunden bist.
  EN: Search results no longer say "offline" while you are connected.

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
