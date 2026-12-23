# Radianite Chocolate 0.9.2 — Living Villages

- Give adult chickens a separate feather timer and add a mature wheat bonus for Fortune axes and hoes. Keep normal seed and death drops.
- Share persistent supplies and worksite checks between Clerics and Weaponsmiths. Upgrade Master Clerics to splash Regeneration II. Feed lambs and calves with an animal-owned cooldown.
- Add trade rewards for Toolsmiths, Fishermen and Cartographers and profession-level protection for Armorers.
- Add short-range defensive throws for Fletchers, Masons and Butchers. Librarians can summon temporary guardians. Nitwits can summon a snow golem after health loss.
- Scope all gameplay hooks to the island Overworld. No terrain, recipe, structure, loot table or global item changes.

# Radianite Chocolate 0.9.1 — Exploration Maps and Village Layouts and Brewing

- Resolve abandoned camp map rewards from accepted structure starts. Prefer a different camp, otherwise sample a village or return an empty map. Leave pool weights and camp frequency unchanged.
- Compare up to eight vanilla village plans by functional buildings, services and estimated street length. Retry through the original jigsaw pools, not by inserting disconnected houses. Trim unused street branches before validation; retain terrain, reservation, foundation and path checks.
- Include Drypond, Igloopond, Cache and Secret in the fallback destination pool.
- Set stack components on qualifying potions in Radianite inventories. Keep vanilla component matching, bottle returns and projectile consumption. Limit hopper insertion to one potion per brewing slot and refuse to brew overfilled slots. Leave Cleric supplies independent.

# Radianite Chocolate 0.9.0 — Village Paths and Alchemy

- Plan continuous street spans between dry banks within each street piece. Preserve flat paths; use mud brick half steps on grades and matching wooden slab decks over short gaps.
- Use bounded fence supports and lateral guardrails over significant drops. Keep protected house volumes, doorway steps, existing building foundations and landmark reservations.
- Cap valid Radianite anvil operations at 20 levels by default. Keep normal XP payment and invalid-operation rejection. Protect only undamaged anvils during use.
- Add shapeless Ember + slimeball → magma cream and a netherrack cross around a fermented spider eye → nether wart. Keep the original magma cream recipe and Ember fuel settings.
- Let tagged undead take non-lethal magic damage during Regeneration at the vanilla Poison cadence. Exclude the Wither and dragon.
- Clerics throw Healing I splash potions at the most injured visible villager, golem or themselves by health fraction. Persist supplies, next throw time and daily quota. Refill at the assigned brewing stand during work, independently of trade restocks.

# Radianite Chocolate 0.8.6 — World Generation & Gameplay Isolation

- Restore a single matching plank course and short fence piles below unsupported village floors. Retain natural support and the existing stair heights.
- Check candidate village layouts against nearby projected vanilla landmarks, including desert pyramids, ruined portals and abandoned camps. Use actual piece boxes, support clearance and the existing bounded retries. Do not remove placed structures.
- Protect house volumes from projected street templates, bridge and stair edits, and late road clearance. Keep exterior approach work.
- Chocolate: exclude site sets from non-island structure states. Require a Radianite Overworld for Ember crafting, its recipe unlock and the Drypond brush hook.
- Chocolate: sample ore bands relative to local Lower World rock depth. Separate per-ore random streams from sculk. Reduce diamond air-exposure discard from 50% to 20%. Keep Pond and Glowshroom exceptions.

# Radianite Chocolate 0.8.5 — Village Refinement and Glowshrooms

- Prefer gentler village centers. Check actual rotated floor elevations and door approaches during the existing bounded layout retries. Use soil, short retaining courses and timber supports instead of continuous cobblestone.
- Plan uphill stairs from the lower walking surface. Check collision shape, landing and headroom before placement. Recheck vegetation in mapped room and street clearance cells after decoration. Keep jigsaw coordinates intact.
- Exclude Tree Rock in Cherry Grove. Force the crystal variant for accepted Cherry Grove talus sites; keep the existing 9:1 normal/crystal pool elsewhere. Blend supported, exposed bottom slabs at grade into gravel. Leave the authored burial logic intact.
- Retain all three lava templates (3:2:2). Probe up to four orientations for the original and fit the lip to the outlet. Require raised natural terrain beneath the reservoir, support, dry clearance and the existing 3D reservation checks.
- Add six original Glowshroom templates as shaded decorations. Check all nine columns for an overhead island, ground support, clearance and existing pieces. Keep vanilla light sources and normal spawn rules.

# Radianite Chocolate 0.8.4 — Structure Placement and Village Integration

- Use the same VillageDeck implementation for both editions. Read rotated template air above floor contacts, protect block entities, clear selected natural obstructions and add short entrance steps where the piece permits.
- Support houses and meeting points with bounded masonry, sandstone in deserts, and timber overhangs. Smooth local street heights, add matching stairs and bridge short gaps between banks. Put rails on extra side boards where the piece has room. Reject unsupported layouts during planning.
- Preview village and major structure pieces before accepting custom sites. Reserve the village envelope including support clearance; allow ordinary ponds only outside buffered piece volumes.
- Compare nearby proposals by seeded priority and 3D separation. Protect caches and secrets ahead of ambient decorations. Limit concentration by estimated usable area. No changes to loot tables, feature salts or spread settings.

# Chocolate 0.8.3 — Performance and Environmental Polish
- Restore valid snow states from the rotated Igloopond template after decoration, clipped to the current chunk. Leave other occupied blocks alone.
- Add sparse upward pointed dripstone to exposed Lower World rock, including open fissures. Keep the powder gap and skip ancient city reference chunks. Add lower.dripstoneEnabled and lower.dripstonePercent.
- Skip impossible cave noise evaluations and the empty band between terrain and powder during chunk fill. Keep block writes, lighting and the floating island engine intact.
- New chunks only. No renderer hooks, new dependencies or Vanilla edition changes.

# Chocolate 0.8.2 — Additional World Generation Corrections
- Check nearby compatible island interiors for Tree Rock and Igloopond. Set their default spacing to 8 and 18 chunks. Keep cold-only Igloopond eligibility and the two-ring site search limit.
- Accept grass, podzol and moss at Tree Rock contacts. Check rotated sparse template supports and blend small gaps under Cache, Drypond and Igloopond. Align the snowy bank at local level 8.
- Add a default 192-block same-island ruined portal anchor exclusion, adjustable through structures.portalGap.
- Preview selected priority structure layouts before accepting environmental sites. Compare their individual pieces with the site in three dimensions. Increase clearance around volcanic formations.
- Resolve ordinary lakes and ponds through the island biome catalog. Retain genuine rivers, marshes and marine habitats. No Lower World, ore or powder snow changes.

# Chocolate 0.8.1 — Natural Integration & Deep Dark Update
- Limit Chocolate site searches to two vanilla spread rings. Test Tree Rock support on actual rotated ground contacts. Keep vanilla start validation.
- Use the rotated inner perimeter median for Drypond, checking rim variation. Restrict both mossy talus variants to temperate, vegetated and rocky biome candidates.
- Preserve Lava Complex solids and lava. Omit unused air, require cave headroom, retain flow openings.
- Restore original crop moss. Gate aquatic formations by shoreline and water type; accept sufficiently wide, level river water.
- Keep podzol at the surface. Open lower caves into varied terrain, switch to deepslate host rock, increase lower diamond attempts and add emerald.
- Bound powder snow to 1–4 layers with small-scale jitter. Existing chunks are not regenerated. Altitude fog deferred.

# Chocolate 0.8.0 — Beneath the Isles
- Add R4/R5 environmental families and weighted variants, retaining legacy Lava Complex aliases. Require water sources and clearance for floating plants. Use four hydrated crop supports. Keep original author templates.
- Integrate R3.1 Cherry Rest 2 cushion and Drypond loot with loaded-only map targets.
- Add independent powder snow boundaries, continuous lower geology, caves, fluid pockets, Deep Dark, vanilla ore and sculk features, and a lower placement path for vanilla Ancient Cities.
- Extend build-time profiles and cross-check vertical bounds. Preserve dimension height, registry IDs, Ember and existing island layout. No retrogen.

# Chocolate 0.7.0 — Discovery & Alchemy
Development build based on the owner-validated Vanilla 0.5.9 engine and Chocolate 0.6.3 site placement system.

- Restore Chocolate site pools, weathering, biome constraints and Secret access pieces with the existing placement hooks.
- Integrate 15 Part I R2 templates and seven loot tables. One weighted pool per family; Cache replaces blaze powder with 1–3 charcoal. Add Cherry Rest and Lava Complex. Adjust the depth of Pond V2 and Drypond Small.
- Keep the original NBT resources for direct placement. Natural Cherry and Lava pools reference copies with redundant exterior air entries omitted. No authored solid, fluid, entity or inventory was redesigned.
- Add Ember, its recipe, recipe advancement, original texture, English and French names and two native fuel providers.
- Add build profile settings for site spacing, weights, activation and both fuel values. No additional runtime dependencies.
