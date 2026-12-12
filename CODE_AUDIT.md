# 0.5.8 code audit

Baseline: the preserved Radiant Isles Vanilla 0.5.7 sources and JAR. See CHANGED_FILES.txt for the file-level comparison. This audit covers entrypoints, resource inventory, generation and spawn paths. It is not a formal proof that every indirectly reachable method is used or thread-safe.

## What was retained

- Fabric initializes the existing mod entrypoint. ChunkGeneratorsMixin registers the existing codecs during bootstrap. The normal preset tag resolves the volumetric generator; prototype codecs stay readable for earlier saves. Lazy biome lookup avoids unbound registry reads. No production class, legacy generator or save-facing codec was removed.
- The apparent duplication between IslandGeometry, VanillaIslandTopography and VolumetricIslandTerrain is partly required for planning, fixed surfaces and old presets. Geometry checks sample the index, not all final terrain blocks. Mixins, optional surface tags and village footprints have indirect consumers and remain packaged. No runtime library was added.
- IslandField caches stay bounded and scoped to the index. No new per-block logging, global chunk scans, or lists tied to visitation order. New SavedData is read from the level during the vanilla monster category pass, not for each block. This assumes the server thread; asynchronous spawn mods were not stress-tested.

## Changes and risks

- Size selection originally cloned enum arrays twice per weighted draw and re-summed constant weights. It now reuses enabled and starter pools and a computed total. A shifted mountain profile no longer requests an unused unshifted lattice column. These remove operations, not a demonstrated overall speedup.
- Build-only Gson parsing generates typed constants, the island dimension and three preset resources. The four JSON sources moved to templates; no second copy is packed. The French translation was removed to give English fallback. The locale system remains. Historical reports are retained in the 0.5.7 archive rather than shipped as current evidence. No method was deleted as dead code; the internal hostile predicate now takes a density argument.
- The two command paths share one implementation. The original spawn predicate runs first. The default profile is pinned independently of the editable input. Generated constants should never be edited. The profile does not cover mod or datapack changes. Large-only settings can cause heavy candidate rejection. Registry-driven external biome exclusions remain datapack based.
- Legacy water calculations must not be confused with the default path. Ocean depths and coverage are configured in WetAtlas, while IslandWaters handles dry lakes and RiverReach handles large rivers. The volumetric sampler retains separate solid runs and applies banks only to the highest run. WetAtlas.softenBanks can reach thin outer columns; shape clamps a lowered target at the run bottom. This can leave a one-block cap. Density crossings and subsequent features are also possible sources. No reported seed/XYZ/block identity was available to distinguish a real isolated block from a connected shelf, a decoration or another vertical layer. No global pruning, bank rewrite or claim of a verified fix. Compare the same coordinates before and after decoration in neighboring chunks before changing the mask.

## Maintenance

Keep the common compiler and world package together for a future Chocolate port. The policy implementation and validation still need dedicated modpack tests. Toolchain downloads, client translations in context, operator permission denial and cross-mod concurrency need independent verification.
