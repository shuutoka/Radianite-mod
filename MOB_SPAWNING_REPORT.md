# Natural hostile spawning · 0.5.9 RC

## Why the old limit did not control turnover
Adaptive takes the smaller of an island tier allowance and 2 + floor(usable samples × allowance / 25), then scales by density and biome, capped by localMax. It samples 25 patches, considers cave versus surface, and checks loaded monsters in a horizontal box of radius 20 with limited vertical reach (±6). Different terraces can be counted separately. The test is per spawn, not a single pack lottery. There is no history: removal immediately gives back capacity. Density works only in adaptive. Vanilla skips all extra checks.

## Local rules
The normal Minecraft 26.3 spawnForChunk monster path checks the original predicate first, then each candidate before insertion. AfterSpawnCallback runs after the main entity is added; the original callback runs first. No additional spawning, culling, forced chunk loads or changes to vanilla global caps. Other spawning mechanisms are not intercepted. Existing living nonpersistent MONSTER mobs, even from other sources, count if visible to the loaded entity index. Movement changes the next query. Passengers and indirect spawns are not independently gated.

- New official worlds: local_cap. Y -60 through 108 inclusive; lower and upper zones off. All live checks exclude mobs whose feet lie in disabled zones. See COMMANDS.md for toggles, migration and tuning.
- The destination 16×16 chunk shares four slots across enabled heights by default. Overlapping islands may share slots: set verticalradius to 24 for separate local bands. The independent proximity check rejects at six existing monsters within 24 blocks of the candidate feet in 3D. Neither limit is a census guarantee around arbitrary observers: two outer mobs can be farther apart than the radius. Movement and later passengers can change counts.
- Up to six successful natural arrivals within 40 blocks in a rolling 2400 game ticks (120 s at 20 TPS). This wider sphere covers neighboring approaches; a full pack consumes the same budget as separate arrivals. The window spans eight 300-tick removal rounds, allowing repeated recovery during a night. This conservative first setting reduced turnover markedly below; it may be too restrictive. No kill tracking. No island-wide or world-wide quota. Spatial buckets of 32×32, exact block-position distance and FIFO expiry, bounded to 16384 entries per dimension. Under extreme load the oldest entries expire early. Restart and settings changes except density clear history.
- Use /rd-mobspawning mode local_cap, /rd-mobspawning replenishment false, /rd-mobspawning mode adaptive or /rd-mobspawning mode vanilla for comparisons. See CONFIGURATION.md for defaults and limits.

## Controlled observations
Fabric server harness, fake player at starter, midnight, 49 forced chunks, 12000 accelerated monster rounds per mode; no entity AI ticks during the rounds. The harness emulates player eligibility, uses 289 spawnable chunks for the cap and stops requesting groups at 70. This stress test does not model real spawn timing, movement or player kills. World random reset per trial; other RNG and server scheduling vary. Samples every 300 rounds. Without removal total is final stock; with removal it sums all 40 pre-clear stocks, a proxy for cumulative arrivals including passengers. Peak chunk and 24-block ball are central-band snapshots, the latter centered on sampled mobs using integer positions. These are not strict postconditions. One live-only trial counted five in one chunk; a repeat excluding persistent entities peaked at four. Cause not isolated.

|Seed / difficulty|Clear every 300|Mode|Total|Inside band|Outside|Peak simultaneous|Peak chunk|Peak ball|Inside per 1200 rounds (clear only)|
|---|---|---|---:|---:|---:|---:|---:|---:|---:|
|0 Hard|false|vanilla|70|45|25|70|15|19|—|
|0 Hard|false|adaptive|23|16|7|23|3|4|—|
|0 Hard|false|live|70|25|45|70|4|7|—|
|0 Hard|false|budget|70|22|48|70|4|7|—|
|0 Hard|true|vanilla|167|103|64|12|8|8|10.3|
|0 Hard|true|adaptive|134|81|53|9|4|4|8.1|
|0 Hard|true|live|158|93|65|10|4|5|9.3|
|0 Hard|true|budget|99|29|70|6|3|5|2.9|
|1 Normal|false|vanilla|71|71|0|71|13|22|—|
|1 Normal|false|adaptive|70|69|1|70|10|15|—|
|1 Normal|false|live|70|70|0|70|4|11|—|
|1 Normal|false|budget|70|66|4|70|4|8|—|
|1 Normal|true|vanilla|2838|2826|12|74|18|34|282.6|
|1 Normal|true|adaptive|2817|2802|15|73|12|19|280.2|
|1 Normal|true|live|2590|2560|30|72|5|13|256.0|
|1 Normal|true|budget|292|271|21|38|4|6|27.1|

Live = local_cap without replenishment; budget = with replenishment. Seed 0: small at -3 104 19. Seed 1: small over/under immense at 19 63 21. Totals cover the surrounding area, not the starter alone. Above 108, crowding can persist; enable regulateabove for testing. Separate seven-tier, cave-only, high-island, multiplayer, Peaceful, real night and external monster tests remain open. No conversion of these figures into expected player kills.
