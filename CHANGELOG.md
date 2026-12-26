## Unreleased

### Improved
- Regen auf der Karte: viele feine, durchsichtige Streifen, nah und fern, die nahen fallen am schnellsten.
  EN: Rain on the map: lots of fine, see-through streaks, near and far, the close ones falling fastest.

### Fixed
- Routen bis vor die Tür: Hört die Route von TomTom weit vor dem Ziel auf, weil TomTom die Straße nicht kennt oder für gesperrt hält, kommt das letzte Stück jetzt aus OpenStreetMap. Die App sagt dir, wenn das so ist.
  EN: Routes all the way: when TomTom's route stops well short of the destination, because it doesn't know the road or has it as closed, the last stretch now comes from OpenStreetMap. The app tells you when it does.
- Straßennamen auf der Karte: In Städten verdrängten Läden und andere Orte fast alle Straßennamen und Straßennummern. Die Namen haben jetzt Vorrang, Tankstellen und Ladesäulen bleiben sichtbar.
  EN: Street names on the map: in towns, shops and other places pushed out nearly all street names and road numbers. The names now come first, and petrol stations and chargers stay visible.
- Android Auto: Mit dem Nahbild der Fahrspuren standen die Spuren kurz vor dem Abbiegen doppelt da.
  EN: Android Auto: with the lane close-up picture, the lanes showed twice shortly before a turn.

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
