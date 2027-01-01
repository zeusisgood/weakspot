<img src="doc/images/icon-transparent.png" alt="" width="96" align="right">

# Weak Spot Mining

[![CurseForge](https://img.shields.io/curseforge/dt/1714015?logo=curseforge&label=CurseForge)](https://www.curseforge.com/minecraft/mc-mods/weakspot)

[日本語](README.md) | English

A Minecraft mod that brings Fortnite's "weak spot" harvesting to Minecraft. A glowing circle (a weak spot) appears while you mine, farm, ride, draw a bow and more. Aim at it to speed things up.

![A weak spot and the combo counter while mining](doc/images/mining-combo.jpg)

## ⬇ Download

- **[CurseForge](https://www.curseforge.com/minecraft/mc-mods/weakspot)**

Supported versions (Minecraft Java Edition):

| Minecraft | Loader | Developed and tested with | Notes |
|---|---|---|---|
| **1.12.2** | Forge | 14.23.5.2860 | Much older Forge builds may not run every feature |
| **1.20.1** | Forge (47.1.32 or later) | 47.1.32 | |
| **1.21.1** | NeoForge | 21.1.264 | |
| **26.3** | NeoForge (26.3.0.119 or later) | 26.3.0.119 | Needs Java 25 |

Pick the file for your Minecraft version on the download page. If you open a 1.21.1 world in 26.3, your stats may not carry over (they may reset to 0).

For multiplayer, install it on the server **and** on every player's client, all on the same mod version (for example 1.15.x) and the same Minecraft version. In single player, only your client needs it.

## Controls

| Key | Action |
|---|---|
| **K** | Weak Spot menu (stats, hit sounds, per-kind on/off, colors and shapes, settings, guide book) |
| **HOME** | Turn all weak spots on or off (for example while building) |
| **Right click** (holding a Weak Spot Target) | 30-second target practice: aim at the red-and-white targets, avoid the yellow ✕. Your best score unlocks new marker looks |

You can change the keys under Options → Controls → Weak Spot Mining.

## Kinds of weak spots

There are 19 kinds: mining, growth, harvest, machine, animal, fishing, bow, melee, throwing, eating, vehicle, ladder, sprint, elytra, portal, swim, fall, sleeping and enchanting. See the [CurseForge page](https://www.curseforge.com/minecraft/mc-mods/weakspot) for how each one works, or the in-game guide book (the Guide button in the K menu). Hitting spots in a row builds a **combo**, and the hit sound climbs the scale.

## Recent updates

### 1.15.0

- Now available for Minecraft 26.3 (NeoForge)

### 1.14.0

- Fixed charges not working in single player; other fixes

### 1.13.8

- Server-side fixes and internal cleanup

## More

- Settings: the Mods menu, or `config/weakspot.cfg` (1.12.2) / `config/weakspot-server.toml` and `config/weakspot-client.toml` (1.20.1, 1.21.1, 26.3). Every setting has an English description.
- Bugs: type `/weakspot bug` in chat to get a link to a prefilled [issue](https://github.com/zeusisgood/weakspot/issues) with your environment.
- Other documents (detailed guide, settings list) are in Japanese: [doc/](doc/).

## For developers

- Each Minecraft version is a separate Gradle build: `mc1.12.2/` (JDK 8, ForgeGradle 3 + Gradle 4.9, Forge 14.23.5.2860), `mc1.20.1/` (JDK 17, ForgeGradle 6 + Gradle 8, Forge 47.1.32), `mc1.21.1/` (JDK 21, ModDevGradle 2 + Gradle 8, NeoForge 21.1.264) and `mc26.3/` (JDK 25, ModDevGradle 2 + Gradle 9, NeoForge 26.3.0.119).
- `cd mc1.12.2 && ./gradlew build` builds and tests (jar in `mc1.12.2/build/libs/`; the same for the other directories). `./gradlew runServer` starts a dev server.
- Both the server and the client need the mod. `common/` holds pure logic with no Minecraft classes (unit-tested, shared by every Minecraft version's build); `lang/` holds the translations; `mc<version>/` holds each Minecraft version's build with its `client/` and `server/` sides.
- Design notes and the release checklist are in Japanese: [doc/development.md](doc/development.md), [doc/architecture.md](doc/architecture.md), [doc/roadmap.md](doc/roadmap.md).
- Issues and pull requests are welcome (in English or Japanese).

## License

[MIT License](LICENSE).

- **Modpacks are welcome.** No permission needed. If you add it to a pack, I'd love to hear about it through an [issue](https://github.com/zeusisgood/weakspot/issues/new/choose) ("Modpack notice"), but it's entirely optional.
- When sharing the mod, a link to the [CurseForge page](https://www.curseforge.com/minecraft/mc-mods/weakspot) is appreciated.

## About the author

I also make VRChat accessories. My pet slime **"Nyaimu"** — also available on CurseForge as the free [Nyaimu Slimeball Texture](https://www.curseforge.com/minecraft/texture-packs/nyaimu-slimeball-texture) pack — is sold on:

- **Jinxxy** (English / overseas): [https://jinxxy.com/zeusisgood/nyaimu](https://jinxxy.com/zeusisgood/nyaimu)
- **BOOTH** (Japanese): [https://zeusisgood.booth.pm/items/5036167](https://zeusisgood.booth.pm/items/5036167)

Updates are posted on X: [@zeus_isgood](https://x.com/zeus_isgood)

Website: [https://zeusisgood.dev/](https://zeusisgood.dev/)
