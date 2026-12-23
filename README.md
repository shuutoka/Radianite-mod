# Radianite

A Fabric world preset for exploring a vertical Overworld of floating islands. Archipelagos, satellites, biome-specific surfaces, inland water, caves, ores and settlements share one deterministic terrain engine.

| Standalone edition | Version | Content |
|---|---|---|
| Vanilla | 0.5.17 | Floating Island World Generation with Minecraft content, adaptive villages, maps and configurable mob regulation |
| Chocolate | 0.9.5 | Enhanced Floating Worlds: the Lower World, powder snow, environmental structures, Ember, alchemy, animal care and Living Villages |
| Cinnamon | Planned | Nemesis World; no implementation or downloadable build |

## Install

Use Minecraft Java **26.3**, Java **25**, Fabric Loader **0.20.1** and Fabric API **0.168.0+26.3**. Check [official releases](https://github.com/shuutoka/Radianite-mod/releases) for published files. Install Fabric API and **one** Radianite JAR in mods on the server and clients. Both alternatives use `radiant_isles`; there is no separate core mod. Back up saves. Create a world and select **Radianite — Floating Islands**. For a new dedicated world use `level-type=radiant_isles\:floating_islands`. Use matching editions and profiles when reopening a save.

## Build from source

Extract the entire ZIP. With JDK 25 on PATH open [START-HERE.html](START-HERE.html) or double-click BUILD-WINDOWS.bat. On Linux/macOS run `sh BUILD-LINUX.sh` or `sh BUILD-MACOS.sh`. Enter the edition when prompted. Verified output goes to **output/**. First use needs internet. No system Gradle installation is required.

Developers: run `./gradlew buildAllEditions` or `.\gradlew.bat buildVanilla`. Direct Gradle builds go to **build/libs/**. Official profiles reproduce the versioned defaults. Custom settings are baked into a separate JAR; a locally built artifact is not a published release.

## Development kit

Phase 1 unifies sources. [Build guide](docs/BUILDING.md) · [Configuration](docs/CONFIGURATION.md) · [Compatibility](docs/COMPATIBILITY.md) · [Commands](docs/COMMANDS.md) · [Known issues](docs/KNOWN_ISSUES.md) · [Contributing](docs/CONTRIBUTING.md) · [Changelog](CHANGELOG.md). Radianite Builder, the planned GitHub Pages visual editor and build-kit exporter, is not available yet. No 26.4 or 26.2 port is included.

Independent, unofficial Minecraft mod. All rights reserved. See [LICENSE](LICENSE).

## Web Builder

The development website is in website/. Run python3 build-tools/web/publish.py --output website/dist and serve that directory with a local HTTP server. The Builder downloads a pinned, hashed source archive and exports a custom project with offline instructions. No browser compilation. To deploy, enable GitHub Pages using GitHub Actions in repository settings, then run the Radianite website workflow. All paths are relative to the repository URL. See docs/BUILDING.md and docs/COMPATIBILITY.md.
