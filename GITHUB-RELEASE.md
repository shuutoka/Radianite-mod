# Radianite Vanilla 0.5.9 — release candidate

- Default to local_cap for new installations. Add independent destination chunk, sphere, altitude and successful arrival limits. Retain vanilla and adaptive modes.
- Extend schema 1 and both operator command roots. Migrate saved density preferences; preserve the terrain fingerprint for mob-only edits.
- Skip walkable street dips, check headroom and support, and tie rails and posts to actual plank placement. Preserve house foundations.
- Reject isolated one-block ocean terrain runs without touching placed blocks or neighboring chunks.
- No changes to content, island placement, dimensions, cave systems or required mods.

**Testing build.** 0.5.7 remains the last owner-approved stable release. Use Minecraft 26.3, Java 25, Fabric Loader 0.20.1 and Fabric API 0.168.0+26.3. Replace your previous mod JAR and back up your world first.

Try `/rd-mobspawning status` and `/rd-mobspawning mode local_cap`. The default central band is Y -60 through 108. Compare a small island over several nights and check new village roads. Report seed, coordinates, difficulty, settings and mod list. Existing chunks are not repaired. See VALIDATION_REPORT.md for test boundaries.

Radianite — A new world, beyond the horizon.
