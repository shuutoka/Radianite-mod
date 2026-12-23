# Radianite Chocolate - Enhanced Floating Worlds

**0.9.2 · Living Villages · Development release**

Start with a seed-selected island and discover ten families of sites across the floating Overworld. Look for beds under cherry trees, brushable gravel in dry basins, and volcanic formations both above and below ground.

## Installation
Use Minecraft Java 26.3, Java 25, Fabric Loader 0.20.1 and Fabric API 0.168.0+26.3. Install radianite-chocolate-0.9.2.jar on both client and server. Install only one edition: the mod ID remains radiant_isles. Remove the Structures test datapack. Back up saves; use a fresh **Radianite — Floating Islands** world for testing. Dedicated preset: `level-type=radiant_isles\:floating_islands`. New sites require new chunks.

## Beneath the Isles
Newly generated chunks include a variable powder snow sheet above a continuous Deep Dark underground. Both are in the Overworld. Use leather boots for walking on powder snow. Scattered upward dripstone now makes some landing sites hazardous. Freezing and fall damage still apply; prepare a controlled descent. Existing chunks are not backfilled. Do not mix world profiles or assume seamless borders in upgraded saves.

## Ember
In a Radianite Overworld, surround one coal with eight charcoal in a crafting table. One Ember (Braise in French) fuels 92 standard smelts or 20 brewing operations by default. Insert it in the brewing fuel slot; potion ingredients remain unchanged. Find it in Ingredients or use `/give @s radiant_isles:ember`. No Ember loot or ore.

## Build
Use JDK 25 and `.\gradlew.bat clean build` on Windows or `./gradlew clean build` on Unix. First build requires network access. The installable JAR is under build/libs. Edit radianite-config.json before building. The reference profile must stay unchanged. No runtime configuration file is required.

[Configuration](CONFIGURATION.md) · [Commands](COMMANDS.md) · [Loot](LOOT.md) · [Development report](DEVELOPMENT_REPORT.md) · [Changes](CHANGELOG.md)

Vanilla 0.5.9 remains the stable world generation edition. Chocolate extends it with sites and selected gameplay items. Cinnamon may reuse this content in a future release. Do not remove a content edition from an active save.

Unofficial project. All rights reserved. Radianite — A new world, beyond the horizon.

## Living Villages

- Give adult chickens a separate feather timer and add a mature wheat bonus for Fortune axes and hoes. Keep normal seed and death drops.
- Share persistent supplies and worksite checks between Clerics and Weaponsmiths. Upgrade Master Clerics to splash Regeneration II. Feed lambs and calves with an animal-owned cooldown.
- Add trade rewards for Toolsmiths, Fishermen and Cartographers and profession-level protection for Armorers.
- Add short-range defensive throws for Fletchers, Masons and Butchers. Librarians can summon temporary guardians. Nitwits can summon a snow golem after health loss.
- Scope all gameplay hooks to the island Overworld. No terrain, recipe, structure, loot table or global item changes.

See CONFIGURATION.md for build settings and DEVELOPMENT_REPORT.md for validation limits.
