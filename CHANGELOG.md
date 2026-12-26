## Unreleased

### New
- Unwetterwarnungen jetzt in fast ganz Europa, in den USA, in Kanada und in Israel. In den neuen Ländern und in Frankreich zählen Warnungen ab der Stufe Orange.
  EN: Severe weather warnings in nearly all of Europe, the USA, Canada and Israel. In the new countries and in France, warnings count from orange on.
- Norwegen: Die Routenauswahl zeigt, wie viele Mautstellen auf der Strecke liegen und was sie höchstens kosten. Dazu kommen Tempolimits und fehlende Blitzer von der Straßenbehörde.
  EN: Norway: the route choice shows how many toll stations are on the way and what they cost at most. Speed limits and missing speed cameras come from the road authority too.
- Schweiz: Ladesäulen auf der Karte (Einstellungen, Ladesäulen im Ausland) und Ladepreise ohne Vertrag, in Euro umgerechnet.
  EN: Switzerland: chargers on the map (Settings, chargers abroad) and prices for charging without a contract, turned into euros.
- Freie Parkplätze in Parkhäusern in Luxemburg, Gent und Südtirol.
  EN: Free spaces in car parks in Luxembourg City, Ghent and South Tyrol.
- Australien: Unfälle, Sperrungen und Baustellen in New South Wales und Spritpreise in Westaustralien. Dazu Spritpreise in Mexiko. Alles ohne Schlüssel.
  EN: Australia: accidents, closures and roadworks in New South Wales, and fuel prices in Western Australia. Fuel prices in Mexico too. All without a key.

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
