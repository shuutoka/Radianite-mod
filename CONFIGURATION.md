# Build configuration · schema 1

Edit only radianite-config.json in the project root. Keep radianite-config.default.json as the reference. On JDK 25 run `.\gradlew.bat prepareRadianiteProfile` for validation or `.\gradlew.bat clean build` for the whole project. On Unix use ./gradlew. Output: build/libs/radianite-vanilla-0.5.9.jar. Install only that mod JAR with Fabric API, not the sources artifact or another edition. Keep a separate copy of each custom profile and its matching JAR.

Prepare checks JSON syntax, duplicates, types, key set, bounds and cross-field constraints. It generates BuildTuning and resources under build/generated/radianite. Changes to the compiler, templates, schema and both inputs feed Gradle's task graph. The JAR contains its own effective JSON. Startup prints the SHA-256 of sorted flattened key/value pairs and whether they match the reference. This describes configuration, not a signature of the binary. Restore the reference file over the editable file to return to defaults.

## Reading the reference

The recommended setting for each key is its **default**. Other allowed values are experimental, including extremes in the ranges. Numeric endpoints are inclusive except that topExclusive is the first unbuildable Y. All fields are required. The following family notes apply to every row below. A change outside mobs changes the saved profile; use a new world. A mob change does not invalidate terrain. See COMPATIBILITY.md.

| Family | Dependencies and effect | Cost and tuning |
|---|---|---|
| schemaVersion | Exactly 1; compiler contract. | No runtime work. |
| world | Both bounds must be multiples of 16. The normal preset changes only the island dimension. | Wider spans add sections and memory; retain −160/320. |
| categories | Min ≤ max for each pair. The two radii are sampled separately. Depth is nominal before shape and satellite limits. Y applies to unforced references. Relief scale applies only to volumetric islands. | Wider or deeper islands can increase sampling, placement rejection and generation cost. |
| starterBiomes | Keep at least one enabled biome and at least one enabled starter of small size or larger. Starter dimensions and altitude follow its category. | The starter is a single fixed-role candidate, not another density pass. |
| layout | Cell width is in blocks. Archipelago eligibility and upper/lower attempts use percentages. Overlap off rejects shared columns even across different elevations. | A narrower cell or many satellites can increase collision work sharply. Try 42–48 first. |
| water | Lake plus river tickets ≤100. Rivers require large or larger. Water depth is limited by the actual shore and rock; coverage includes a seeded perturbation. | Wider basins require more sampling. Suggested width scales 90–110. |
| caves | Min Y ≤ max Y. Weights must have a positive sum. Disable to bypass internal carving and region assignment; low satellites remain distinct. | Larger openings can expose more surfaces. Keep width and density near 100. |
| biomes | External selection requires an installed, tagged matching family. | Features can be expensive; changing installed packs is outside profile detection. |
| structures | Spacing caps only reduce existing spread spacing, never increase it. An already tighter set will be unchanged. Adaptation off retains independent safety checks. External switch affects additional recognized sets. | Smaller spacing increases candidates; reducing deck support can reject more villages. |
| mobs | Density, radius, localMax and cave/surface allowances apply only to adaptive. | Larger radius scans more loaded entities. Start at 75–125 percent. |

Weights are normalized by the sum of enabled main categories. E.g. doubling small does not double observed small islands. Cluster anchors and companions have role tables, disabled proposals are filtered, and validation may reject candidates. The guaranteed starter is drawn separately. Leave the safe spawn checks in place.

## Examples

- For only small categories, disable medium, large, huge and gigantic and clear medium.starter under categories. Keep small.starter enabled. Set layout.archipelagoPercent to 0 for no clusters.
- For large categories only, disable micro, tiny, small and medium. Clear both original starter flags and enable large.starter. Try layout.cellBlocks 68. Expect very sparse terrain.
- For a custom hostile target choose adaptive and change mobs.densityPercent to 150. Use /rd-mobspawning reset to restore 1.5 after an override.

## Deliberate limits

The sampler's domain, physical safety checks, collision reach, dry spawn checks, independent cave satellite roles, biome family membership and role-specific probability tables remain internal. There is no global scaling of every biome, arbitrary spawn biome ID, independent per-tier mob formula, minimum count guarantee or draggable sea level. External ID exclusions use the existing datapack tag rather than hardcoded mod dependencies. See EXTERNAL-BIOMES.md. Spacing caps cannot override datapacks that replace placement algorithms. Legacy JVM settings, especially radiant_isles.villageSpacing, should be removed for controlled comparisons.

## Complete parameter reference

| Key | Type | Default / recommended | Allowed | Meaning |
|---|---|---:|---|---|
| `schemaVersion` | int | 1 | 1–1 | Build schema version. |
| `world.minY` | int | -160 | -512–-64 | Inclusive world floor, multiple of 16. Extra space stays empty. |
| `world.topExclusive` | int | 320 | 320–512 | Exclusive ceiling, multiple of 16. Does not stretch islands. |
| `layout.cellBlocks` | int | 44 | 36–72 | Placement cell width; smaller cells produce more candidates per area. |
| `layout.archipelagoPercent` | int | 52 | 0–100 | Share of zones eligible for an archipelago anchor. |
| `layout.verticalOverlap` | bool | true | true / false | Allow separated islands to share a horizontal reservation. |
| `layout.verticalClearance` | int | 12 | 8–32 | Minimum clearance for vertical stacking, in blocks. |
| `layout.upperSatelliteChance` | int | 32 | 0–100 | Ordinary parent chance (%) to try high satellites. |
| `layout.lowerSatelliteChance` | int | 28 | 0–100 | Ordinary parent chance (%) to try low satellites. |
| `layout.clusterUpperChance` | int | 62 | 0–100 | Archipelago high satellite chance (%). |
| `layout.clusterLowerChance` | int | 54 | 0–100 | Archipelago low satellite chance (%). |
| `layout.verticalSatelliteLimit` | int | 24 | 1–24 | Cap each vertical role per parent, before collision tests. |
| `layout.satelliteGapMax` | int | 56 | 0–56 | Maximum edge gap for high and low satellites. |
| `layout.extraVerticalOffset` | int | 0 | 0–16 | Additional height difference for high and low satellites. |
| `caves.enabled` | bool | true | true / false | Generate island cave networks and internal cave biomes. |
| `caves.ordinary` | int | 80 | 0–1000 | Eligible underground region ticket weight; depth and thickness restrictions still apply. |
| `caves.lush` | int | 10 | 0–1000 | Eligible underground region ticket weight; depth and thickness restrictions still apply. |
| `caves.dripstone` | int | 8 | 0–1000 | Eligible underground region ticket weight; depth and thickness restrictions still apply. |
| `caves.deepDark` | int | 2 | 0–1000 | Eligible underground region ticket weight; depth and thickness restrictions still apply. |
| `caves.tunnelWidthPercent` | int | 100 | 60–150 | Scale main gallery widths within the solid envelope. |
| `caves.chamberWidthPercent` | int | 100 | 60–150 | Scale horizontal chamber radius. |
| `caves.minY` | int | -64 | -64–250 | Lowest cave subtraction Y. |
| `caves.maxY` | int | 319 | -60–319 | Highest cave subtraction Y. |
| `caves.tunnelDensityPercent` | int | 100 | 50–150 | Scale the spaghetti field acceptance threshold. |
| `caves.chamberDensityPercent` | int | 100 | 50–150 | Adjust the cheese-noise opening threshold. |
| `caves.cliffOpeningOneIn` | int | 4 | 1–64 | Chance denominator for an eligible gallery to pierce the cliff. |
| `biomes.external` | bool | true | true / false | Allow compatible tagged external Overworld biomes. |
| `biomes.externalOneIn` | int | 5 | 1–1000 | One-in-N selection rate, conditional on family membership. |
| `water.lakePercent` | int | 28 | 0–100 | Eligible dry-island lake ticket (%). |
| `water.riverPercent` | int | 25 | 0–100 | Eligible large dry-island river ticket (%) after lake tickets. |
| `water.waterfallOneIn` | int | 4 | 1–100 | One-in-N chance to attempt a connection to a lower pool. |
| `water.lakeSizePercent` | int | 100 | 65–125 | Scale dry-island lake footprints; the rock envelope still bounds the shore. |
| `water.deepOceanDepth` | int | 28 | 8–36 | Depth cap for deep oceans before shore and thickness constraints. |
| `water.warmOceanDepth` | int | 9 | 3–14 | Warm ocean depth cap. |
| `water.oceanDepth` | int | 17 | 6–26 | Ordinary ocean depth cap. |
| `water.deepCoverage` | int | 85 | 50–90 | Deep ocean target coverage percent. |
| `water.oceanCoverage` | int | 78 | 50–85 | Ocean target coverage percent. |
| `water.riverWidthPercent` | int | 100 | 50–150 | Scale river width before containment tests. |
| `structures.adapt` | bool | true | true / false | Use island family frequency policies; void rejection remains active. |
| `structures.external` | bool | true | true / false | Adapt recognized external village and temple sets. |
| `structures.villageSpacing` | int | 14 | 4–64 | Maximum random-spread spacing in chunks for village families. |
| `structures.mansionSpacing` | int | 65 | 24–100 | Mansion placement spacing cap in chunks. |
| `structures.foundations` | bool | true | true / false | When off, reject village pieces requiring an adaptive platform. |
| `structures.ocean_ruinsSpacing` | int | 16 | 1–100 | Random-spread spacing cap (chunks) for ocean_ruins. |
| `structures.shipwrecksSpacing` | int | 18 | 1–100 | Random-spread spacing cap (chunks) for shipwrecks. |
| `structures.ocean_monumentsSpacing` | int | 32 | 1–100 | Random-spread spacing cap (chunks) for ocean_monuments. |
| `structures.strongholdsSpacing` | int | 48 | 1–100 | Random-spread spacing cap (chunks) for strongholds. |
| `structures.ruined_portalsSpacing` | int | 23 | 1–100 | Random-spread spacing cap (chunks) for ruined_portals. |
| `structures.desert_pyramidsSpacing` | int | 16 | 1–100 | Random-spread spacing cap (chunks) for desert_pyramids. |
| `structures.jungle_templesSpacing` | int | 16 | 1–100 | Random-spread spacing cap (chunks) for jungle_temples. |
| `structures.igloosSpacing` | int | 18 | 1–100 | Random-spread spacing cap (chunks) for igloos. |
| `structures.swamp_hutsSpacing` | int | 17 | 1–100 | Random-spread spacing cap (chunks) for swamp_huts. |
| `structures.pillager_outpostsSpacing` | int | 18 | 1–100 | Random-spread spacing cap (chunks) for pillager_outposts. |
| `structures.mineshaftsSpacing` | int | 1 | 1–100 | Random-spread spacing cap (chunks) for mineshafts. |
| `structures.trial_chambersSpacing` | int | 18 | 1–100 | Random-spread spacing cap (chunks) for trial_chambers. |
| `structures.trail_ruinsSpacing` | int | 17 | 1–100 | Random-spread spacing cap (chunks) for trail_ruins. |
| `mobs.mode` | string | local_cap | vanilla / adaptive / local_cap | Choose vanilla, adaptive or local_cap. |
| `mobs.chunkEnabled` | bool | true | true / false | Check the destination chunk. |
| `mobs.chunkLimit` | int | 4 | 1–128 | Live monsters per destination chunk inside enabled zones. |
| `mobs.verticalRadius` | int | 0 | 0–128 | Zero counts the entire regulated column; positive values limit Y distance in blocks. |
| `mobs.proximityEnabled` | bool | true | true / false | Check all loaded neighbors in a sphere. |
| `mobs.proximityLimit` | int | 6 | 1–128 | Maximum live monsters in the sphere. |
| `mobs.proximityRadius` | int | 24 | 1–64 | Sphere radius in blocks. |
| `mobs.altitudeEnabled` | bool | true | true / false | Use the three altitude zones. Off regulates all heights. |
| `mobs.minY` | int | -60 | -512–511 | First central block, inclusive. |
| `mobs.maxY` | int | 108 | -512–511 | Last central block, inclusive. |
| `mobs.regulateBelow` | bool | false | true / false | Apply limits below minY. |
| `mobs.regulateCentral` | bool | true | true / false | Apply limits inside the interval. |
| `mobs.regulateAbove` | bool | false | true / false | Apply limits above maxY. |
| `mobs.replenishment` | bool | true | true / false | Apply a rolling budget to successful natural monster spawns. |
| `mobs.budget` | int | 6 | 1–128 | Allowed successful natural spawns near a candidate within the window. |
| `mobs.budgetRadius` | int | 40 | 1–64 | Rolling budget sphere radius in blocks. |
| `mobs.windowTicks` | int | 2400 | 20–12000 | Window duration in game ticks; 20 ticks per second at full speed. |
| `mobs.enabled` | bool | true | true / false | Allow regulation in the selected mode. |
| `mobs.densityPercent` | int | 100 | 10–400 | Default target multiplier as a percentage. |
| `mobs.radius` | int | 20 | 8–32 | Horizontal search radius for loaded natural hostile mobs. |
| `mobs.localMax` | int | 8 | 1–32 | Upper bound on a local cap; no existing mobs are removed. |
| `mobs.caveAllowance` | int | 5 | 1–12 | Additional local cap for 25 usable cave patches. |
| `mobs.surfaceAllowance` | int | 7 | 1–12 | Additional local cap for 25 usable surface patches. |
| `categories.micro.enabled` | bool | true | true / false | Allow this category. |
| `categories.micro.weight` | int | 600 | 1–10000 | Relative main-island weight; other roles retain their own selection tables. |
| `categories.micro.minRadius` | int | 2 | 2–4 | Minimum X/Z radius in blocks. |
| `categories.micro.maxRadius` | int | 4 | 2–4 | Maximum X/Z radius; constrained by the original spatial reservation. |
| `categories.micro.minDepth` | int | 2 | 2–5 | Minimum nominal cone depth. |
| `categories.micro.maxDepth` | int | 5 | 2–5 | Maximum nominal cone depth before taper and satellite caps. |
| `categories.micro.minY` | int | 48 | -12–188 | Minimum reference altitude for ordinary unforced main islands. |
| `categories.micro.maxY` | int | 104 | -12–188 | Maximum reference altitude for ordinary unforced main islands. |
| `categories.micro.gap` | int | 1 | 1–56 | Horizontal separation allowance in blocks. |
| `categories.micro.starter` | bool | false | true / false | Include in the starter pool (small or larger; must be enabled). |
| `categories.micro.reliefPercent` | int | 100 | 75–125 | Vertical relief scale for the volumetric terrain sampler. |
| `categories.tiny.enabled` | bool | true | true / false | Allow this category. |
| `categories.tiny.weight` | int | 560 | 1–10000 | Relative main-island weight; other roles retain their own selection tables. |
| `categories.tiny.minRadius` | int | 6 | 6–10 | Minimum X/Z radius in blocks. |
| `categories.tiny.maxRadius` | int | 10 | 6–10 | Maximum X/Z radius; constrained by the original spatial reservation. |
| `categories.tiny.minDepth` | int | 8 | 2–15 | Minimum nominal cone depth. |
| `categories.tiny.maxDepth` | int | 15 | 2–15 | Maximum nominal cone depth before taper and satellite caps. |
| `categories.tiny.minY` | int | 44 | -12–188 | Minimum reference altitude for ordinary unforced main islands. |
| `categories.tiny.maxY` | int | 116 | -12–188 | Maximum reference altitude for ordinary unforced main islands. |
| `categories.tiny.gap` | int | 2 | 1–56 | Horizontal separation allowance in blocks. |
| `categories.tiny.starter` | bool | false | true / false | Include in the starter pool (small or larger; must be enabled). |
| `categories.tiny.reliefPercent` | int | 100 | 75–125 | Vertical relief scale for the volumetric terrain sampler. |
| `categories.small.enabled` | bool | true | true / false | Allow this category. |
| `categories.small.weight` | int | 300 | 1–10000 | Relative main-island weight; other roles retain their own selection tables. |
| `categories.small.minRadius` | int | 16 | 16–28 | Minimum X/Z radius in blocks. |
| `categories.small.maxRadius` | int | 28 | 16–28 | Maximum X/Z radius; constrained by the original spatial reservation. |
| `categories.small.minDepth` | int | 16 | 2–28 | Minimum nominal cone depth. |
| `categories.small.maxDepth` | int | 28 | 2–28 | Maximum nominal cone depth before taper and satellite caps. |
| `categories.small.minY` | int | 40 | -12–188 | Minimum reference altitude for ordinary unforced main islands. |
| `categories.small.maxY` | int | 124 | -12–188 | Maximum reference altitude for ordinary unforced main islands. |
| `categories.small.gap` | int | 4 | 1–56 | Horizontal separation allowance in blocks. |
| `categories.small.starter` | bool | true | true / false | Include in the starter pool (small or larger; must be enabled). |
| `categories.small.reliefPercent` | int | 100 | 75–125 | Vertical relief scale for the volumetric terrain sampler. |
| `categories.medium.enabled` | bool | true | true / false | Allow this category. |
| `categories.medium.weight` | int | 180 | 1–10000 | Relative main-island weight; other roles retain their own selection tables. |
| `categories.medium.minRadius` | int | 29 | 29–48 | Minimum X/Z radius in blocks. |
| `categories.medium.maxRadius` | int | 48 | 29–48 | Maximum X/Z radius; constrained by the original spatial reservation. |
| `categories.medium.minDepth` | int | 28 | 2–48 | Minimum nominal cone depth. |
| `categories.medium.maxDepth` | int | 48 | 2–48 | Maximum nominal cone depth before taper and satellite caps. |
| `categories.medium.minY` | int | 28 | -12–188 | Minimum reference altitude for ordinary unforced main islands. |
| `categories.medium.maxY` | int | 140 | -12–188 | Maximum reference altitude for ordinary unforced main islands. |
| `categories.medium.gap` | int | 8 | 1–56 | Horizontal separation allowance in blocks. |
| `categories.medium.starter` | bool | true | true / false | Include in the starter pool (small or larger; must be enabled). |
| `categories.medium.reliefPercent` | int | 100 | 75–125 | Vertical relief scale for the volumetric terrain sampler. |
| `categories.large.enabled` | bool | true | true / false | Allow this category. |
| `categories.large.weight` | int | 80 | 1–10000 | Relative main-island weight; other roles retain their own selection tables. |
| `categories.large.minRadius` | int | 56 | 56–72 | Minimum X/Z radius in blocks. |
| `categories.large.maxRadius` | int | 72 | 56–72 | Maximum X/Z radius; constrained by the original spatial reservation. |
| `categories.large.minDepth` | int | 88 | 2–104 | Minimum nominal cone depth. |
| `categories.large.maxDepth` | int | 104 | 2–104 | Maximum nominal cone depth before taper and satellite caps. |
| `categories.large.minY` | int | 16 | -12–188 | Minimum reference altitude for ordinary unforced main islands. |
| `categories.large.maxY` | int | 156 | -12–188 | Maximum reference altitude for ordinary unforced main islands. |
| `categories.large.gap` | int | 22 | 1–56 | Horizontal separation allowance in blocks. |
| `categories.large.starter` | bool | false | true / false | Include in the starter pool (small or larger; must be enabled). |
| `categories.large.reliefPercent` | int | 100 | 75–125 | Vertical relief scale for the volumetric terrain sampler. |
| `categories.huge.enabled` | bool | true | true / false | Allow this category. |
| `categories.huge.weight` | int | 32 | 1–10000 | Relative main-island weight; other roles retain their own selection tables. |
| `categories.huge.minRadius` | int | 80 | 80–144 | Minimum X/Z radius in blocks. |
| `categories.huge.maxRadius` | int | 144 | 80–144 | Maximum X/Z radius; constrained by the original spatial reservation. |
| `categories.huge.minDepth` | int | 108 | 2–124 | Minimum nominal cone depth. |
| `categories.huge.maxDepth` | int | 124 | 2–124 | Maximum nominal cone depth before taper and satellite caps. |
| `categories.huge.minY` | int | 0 | -12–188 | Minimum reference altitude for ordinary unforced main islands. |
| `categories.huge.maxY` | int | 172 | -12–188 | Maximum reference altitude for ordinary unforced main islands. |
| `categories.huge.gap` | int | 36 | 1–56 | Horizontal separation allowance in blocks. |
| `categories.huge.starter` | bool | false | true / false | Include in the starter pool (small or larger; must be enabled). |
| `categories.huge.reliefPercent` | int | 100 | 75–125 | Vertical relief scale for the volumetric terrain sampler. |
| `categories.gigantic.enabled` | bool | true | true / false | Allow this category. |
| `categories.gigantic.weight` | int | 8 | 1–10000 | Relative main-island weight; other roles retain their own selection tables. |
| `categories.gigantic.minRadius` | int | 160 | 160–256 | Minimum X/Z radius in blocks. |
| `categories.gigantic.maxRadius` | int | 256 | 160–256 | Maximum X/Z radius; constrained by the original spatial reservation. |
| `categories.gigantic.minDepth` | int | 124 | 2–150 | Minimum nominal cone depth. |
| `categories.gigantic.maxDepth` | int | 150 | 2–150 | Maximum nominal cone depth before taper and satellite caps. |
| `categories.gigantic.minY` | int | -12 | -12–188 | Minimum reference altitude for ordinary unforced main islands. |
| `categories.gigantic.maxY` | int | 188 | -12–188 | Maximum reference altitude for ordinary unforced main islands. |
| `categories.gigantic.gap` | int | 56 | 1–56 | Horizontal separation allowance in blocks. |
| `categories.gigantic.starter` | bool | false | true / false | Include in the starter pool (small or larger; must be enabled). |
| `categories.gigantic.reliefPercent` | int | 100 | 75–125 | Vertical relief scale for the volumetric terrain sampler. |
| `starterBiomes.plains` | bool | true | true / false | Include plains in the safe starter pool. |
| `starterBiomes.forest` | bool | true | true / false | Include forest in the safe starter pool. |
| `starterBiomes.birch_forest` | bool | true | true / false | Include birch_forest in the safe starter pool. |
| `starterBiomes.taiga` | bool | true | true / false | Include taiga in the safe starter pool. |
| `starterBiomes.snowy_plains` | bool | true | true / false | Include snowy_plains in the safe starter pool. |
| `starterBiomes.meadow` | bool | true | true / false | Include meadow in the safe starter pool. |
| `starterBiomes.savanna` | bool | true | true / false | Include savanna in the safe starter pool. |
| `starterBiomes.desert` | bool | true | true / false | Include desert in the safe starter pool. |

## 0.5.9 additions
All 17 new fields are required for new builds. Copy them from the supplied reference when upgrading custom JSON. minY ≤ maxY and both must be inside the configured dimension. Vanilla bypasses regulation. Adaptive uses the original density logic. Local_cap ignores density and applies all enabled local checks together. See COMMANDS.md for runtime names and MOB_SPAWNING_REPORT.md for the experimental defaults.
