# TierPing

Client-side Fabric mod for Minecraft 26.1–26.4 that shows a player's MCTiers / Subtiers PvP rank (`HT1`, `LT2`, `HT3`, etc.) and live ping next to their nametag.

## Features

- Displays MCTiers and Subtiers ranks (`HT1`–`LT5`, plus retired/peak support) right next to in-world player nametags
- Shows live color-coded ping (`ms`) next to each player's name
- Optional tab list integration (`/tierping tab`)
- Async HTTP lookups with in-memory caching and automatic rate-limit backoff so rendering never stutters
- Preserves existing server nametag prefixes, ranks, and team colors
- Configurable in-game with `/tierping` (or `/tpn`) or by editing `config/tierping.json`

## Building

Requires JDK 25.

```bash
./gradlew build
```

Compiled jars are written to `build/libs/`.

## License

MIT
