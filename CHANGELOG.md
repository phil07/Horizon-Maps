## Unreleased

### New
- Straßenname in Schilderfarben: auf Wunsch wie die Schilder des Landes, in Deutschland blau auf der Autobahn und sonst gelb.
  EN: Road name in the colours of road signs, if you like: green in the US, or blue on motorways and green on other roads in the UK.
- Höhe auf Android Auto: deine Höhe über dem Meer über dem Tacho. Einschaltbar unter „Android Auto“.
  EN: Altitude on Android Auto: your height above sea level, above your speed. Switched on under "Android Auto".
- Schalter für beleuchtete Fenster bei Nacht und für Geschäfte und andere Orte auf der Karte.
  EN: Switches for lit windows at night and for shops and other places on the map.
- Spritpreise in Slowenien, ohne Schlüssel.
  EN: Fuel prices in Slovenia, with no key needed.
- Belgische Stimme für niederländische Ansagen, wenn dein Handy eine hat.
  EN: A Belgian voice for directions in Dutch, if your phone has one.

### Improved
- Kreisverkehr: Ausfahrt und Straße bleiben auf der Abbiegekarte, bis du wieder draußen bist. Erst dann wird die nächste Abbiegung angesagt.
  EN: Roundabouts: the exit and its road stay on the turn card until you're out of it. Only then is the next turn announced.
- Autobahnausfahrten werden bei Autobahntempo schon 3 km vorher angesagt.
  EN: Motorway exits are announced 3 km (2 miles) ahead at motorway speed.
- Mehrere Autos: Jedes merkt sich jetzt auch seinen Pfeil oder sein 3D-Modell.
  EN: Several cars: each one now keeps its own arrow or 3D model too.
- Android Auto: Der Melde-Knopf ist auf breiten Touchscreens orange wie am Handy, und die Quellen der Karte stehen als kleiner Text statt als blaues „i“.
  EN: Android Auto: the Report button is orange as on the phone on wide touch screens, and the map's makers are in small text instead of the blue "i".
- Straßenbahnhaltestellen haben ein eigenes Symbol, und mehr runde Tanks und Silos sind ohne Fenster.
  EN: Tram stops have an icon of their own, and more round tanks and silos have no windows.

### Fixed
- Umweltzonen meiden: Auf langen Strecken wurden nur einige Zonen umfahren.
  EN: Avoiding clean air zones: on long trips only some of them were kept out of.
- Gestörtes GPS: Meldet es plötzlich einen Ort in einer anderen Stadt, richtet sich die App nach WLAN und Mobilfunk, bis es wieder stimmt.
  EN: Jammed GPS: when it suddenly says you're in another city, the app goes by Wi-Fi and phone masts until it makes sense again.
- Gespeicherte Orte sitzen auf dem Ort selbst statt auf der Straße daneben. Ältere müssen dafür eventuell neu ausgewählt werden.
  EN: Saved places sit on the place itself, not on the road beside it. Older ones may need choosing once more.
- Die Tastatur öffnet sich beim Hinzufügen eines Ortes erst, wenn du auf das Suchfeld tippst.
  EN: When you add a place, the keyboard waits for a tap on the search box.
- Kroatien: Veraltete Spritpreise werden nicht mehr gezeigt. Die amtliche Liste steht seit dem 22. Oktober still.
  EN: Croatia: out-of-date fuel prices no longer show. The official list has stood still since 22 October.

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
