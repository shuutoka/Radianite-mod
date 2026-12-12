# External biomes

After registry binding, IslandBiomeCatalog sorts non-Minecraft candidates from #minecraft:is_overworld into compatible families. The starter remains vanilla. The default one-in-five draw only runs meaningfully when the family has members. Cave replacements are limited to eligible regions. A datapack can exclude specific optional IDs by adding them to the biome tag radiant_isles:exclude, using entries with required=false. Nether and End tags are excluded. Untyped candidates may be skipped.

A radiant_isles:surface/<block namespace>/<block path> biome tag can select a registered solid block without a block entity. This is not a full climate or material-rule merger. See the shipped Origin Valley tag. Keep the same biome packs when reopening a save. BOP sample results are in VALIDATION_REPORT.md.
