# Compatibility and saves

Use one edition and one profile. The stable identifiers are radiant_isles, radiant_isles:floating_islands and radiant_isles:volume_islands. Display text and filenames change independently. No conversion of region files or level.dat is performed.

The current preset uses radiant_isles:islands at −160 through 319. Its build resource and generator agree on dimension height. The geological noise, cave lattice and ore reference remain −64 through 319. Extra height does not add a lower world. Legacy presets and previously serialized dimension types may retain other limits.

Both generator codecs check build_profile. A missing value means official, allowing legacy official saves. Custom terrain settings write a SHA-256 profile identifier. A different profile is rejected during generator decoding. Retain the JAR and JSON: the identifier cannot recreate them. Mob-only and Ember-only edits do not change this key. It does not cover mod lists, code modifications, datapack changes, or legacy villageSpacing JVM overrides. Do not downgrade custom saves: older code cannot enforce this guard. Never use an experimental recovery or safe-mode prompt to convert a mismatched world. Start a fresh save instead.

Biomes O’ Plenty is optional; see [external biomes](EXTERNAL-BIOMES.md). No certification for CTOV, Lios, Terralith or arbitrary datapack replacements. The server-side checks are recorded in [the development report](DEVELOPMENT_REPORT.md).

## 0.5.9 migration
New settings default to local_cap. With no saved override, the installed profile applies. An older explicit enabled or density value without selected_mode preserves adaptive as the selected mode and honors a disabled state. Use mode local_cap to opt in. Existing terrain is not rewritten. For custom builds copy the new mobs fields into the old source profile before compiling; never change the reference file. World-specific values are stored separately from build defaults.

Chocolate adds registered items. Match client and server builds. This release has not been tested for edition switching or downgrades.
