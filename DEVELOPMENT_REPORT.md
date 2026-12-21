# Radianite Chocolate 0.9.1 — Exploration Maps and Village Layouts and Brewing

- Resolve abandoned camp map rewards from accepted structure starts. Prefer a different camp, otherwise sample a village or return an empty map. Leave pool weights and camp frequency unchanged.
- Compare up to eight vanilla village plans by functional buildings, services and estimated street length. Retry through the original jigsaw pools, not by inserting disconnected houses. Trim unused street branches before validation; retain terrain, reservation, foundation and path checks.
- Include Drypond, Igloopond, Cache and Secret in the fallback destination pool.
- Set stack components on qualifying potions in Radianite inventories. Keep vanilla component matching, bottle returns and projectile consumption. Limit hopper insertion to one potion per brewing slot and refuse to brew overfilled slots. Leave Cleric supplies independent.

## Implementation and checks

The common chest reward sequence could claim or locate a destination and render a biome preview during loot creation. The replacement intercepts that camp map sequence only under the island generator. It scans at most 4,096 cached start records per roll, skips the containing structure, and chooses the closest known camp or samples alternatives uniformly by site. No chunk generation, locate call or preview rasterization is requested by the replacement. Terrain appears during exploration. The index is populated during generation and chunk load, not persisted separately. Unloaded starts not seen since restart, evicted entries and unexplored destinations can be missed. Maps are based on accepted starts, not an inspection of surviving blocks.

Compiled with JDK 25 (Prepare, javac and jar directly, not a Gradle invocation). Local offline Fabric 26.3 dedicated servers with a separate test harness, seed 1. Common chest loot seed 534201: empty index and out-of-range target returned empty maps. A generated snowy village produced a named, marked map. Controlled tests, not a latency guarantee. No second natural camp or every alternate family verified in play.

Seed 1, snowy village at chunk (-11,-47): the Chocolate 0.9.0 save had 13 functional buildings and 34 street pieces (304 estimated blocks). Both updates produced 13 buildings and 19 street pieces (215 estimated blocks), a 29% reduction in estimated length. A plains start at (-22,-58) retained three buildings and four street pieces in both editions. Empty-index loot unpack took 6 ms in Vanilla and 8 ms in Chocolate on the final runs. The fallback marker was at X -170, Z -748.

The street metric sums the longer horizontal bounding-box side of street pieces, not actual walking distance. Counts exclude farm, pen, stable, accessory and meeting point templates. No universal ratio is guaranteed. Ambiguous parent links are retained; trimming skips plans over 256 pieces. Existing chunks are not rebuilt. Client navigation, visuals and full gameplay remain owner checks.

## Chocolate potion checks

Server inventory: 17 water potions merged to 16 + 1; Healing remained distinct. Inventory serialization and reload preserved 16, splitting returned 4. Drinking left 15 and returned one bottle. Throwing and dispenser activation each consumed one splash potion from eight. Direct hopper transfer of five filled three single slots and left two; overfilled input failed the brew check. Brewing produced awkward, then splash (limit 8), then lingering (limit 1). In an ordinary preset with Chocolate, drinkable and splash limits stayed at one, as in the Vanilla edition. No client drag/drop simulation or third-party container tests. Limits travel with the stack; unusual containers or unhandled acquisition routes may retain vanilla limits until inventory handling.
