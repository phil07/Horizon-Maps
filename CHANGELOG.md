## Unreleased

### New
- Spritpreise in Dänemark, Kroatien, Island, Moldau und Québec, ohne Schlüssel: in der Tankliste, in der Suche, auf der Route und in Android Auto.
  EN: Fuel prices in Denmark, Croatia, Iceland, Moldova and Québec, with no key: in the fuel list, the search, along the route and in Android Auto.

### Improved
- Regen auf der Karte: kleinere, schlanke, gleichmäßige Tropfen, und er bleibt nicht mehr stehen, wenn die Karte stillsteht.
  EN: Rain on the map: smaller, slim, even drops, and it no longer pauses when the map is still.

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
