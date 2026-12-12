# Radianite Vanilla - Floating Island World Generation

**0.5.9 release candidate** · The last owner-validated stable release is Radiant Isles Vanilla 0.5.7.

Start on a seed-selected island and explore the Overworld vertically. Seven sizes of floating islands form archipelagos, with clear skies between groups. Different layers can carry forests, caves, oceans and villages. The Nether and End keep their normal generators.

Radianite is an independent, unofficial Minecraft mod project inspired by the atmosphere and imaginative worlds of the Radiant manga. It is not affiliated with or endorsed by the creators, publishers or rights holders of Radiant.

## Editions

- **Radianite Vanilla - Floating Island World Generation** uses existing Minecraft content. This archive builds Vanilla only.
- **Radianite Chocolate - Enhanced Floating Worlds** adds original structures and exploration mechanics using existing Minecraft content. No new Chocolate build here.
- **Radianite Cinnamon - Nemesis World** is planned for original blocks, items, creatures and biomes.

## Start playing

1. Use Minecraft Java 26.3, Java 25, Fabric Loader 0.20.1 and Fabric API 0.168.0+26.3.
2. Remove the older edition from the mods folder and install Fabric API and one Radianite JAR. Use matching profiles on the server and clients. The internal ID remains `radiant_isles`.
3. Create a world and choose **Radianite — Floating Islands**. On a new dedicated server set `level-type=radiant_isles\:floating_islands` in server.properties. Selecting a preset does not convert an existing world.
4. Operators can run `/radianite mobspawning status` or `/rd-mobspawning status`. Read [Commands](COMMANDS.md) for mode selection and reset. New profiles use experimental local limits; see [balance results](MOB_SPAWNING_REPORT.md).

## Building and upgrading

Use JDK 25. On Windows run `.\gradlew.bat clean build`; on Linux/macOS run `./gradlew clean build`. Dependencies download on the first run. Install the non-sources JAR under build/libs. Edit the root configuration before compiling a custom build. See [settings and safe ranges](CONFIGURATION.md). No external config file is needed at runtime.

Back up the full save and retain the previous JAR. Copies of 0.5.7 and 0.5.8 worlds were opened and saved with the official profile. Changed world profiles require separate worlds. [Compatibility](COMPATIBILITY.md) explains the limits, including optional Biomes O' Plenty support. [Known issues](KNOWN_ISSUES.md) include rare floating fragments on ocean rims. [Roadmap](ROADMAP.md) covers the next checks.

[Changes](CHANGELOG.md) · [Mob spawning](MOB_SPAWNING_REPORT.md) · [Performance](PERFORMANCE_REPORT.md) · [Validation](VALIDATION_REPORT.md)

## License

The inherited mod metadata declares All Rights Reserved. No new license is granted. Minecraft and third-party projects belong to their respective owners.
