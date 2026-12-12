# Hostile mob regulation

Run in a Radianite dimension with gamemaster permission (operator level 2 or equivalent; cheats in singleplayer). The server owns the settings. Both roots offer the same Brigadier suggestions.

| Command | Result |
|---|---|
| `/radianite mobspawning status` | Read current and embedded values, custom status, horizontal radius and maximum local cap. |
| `/rd-mobspawning true` | Apply an extra local cap to subsequent natural monster attempts. |
| `/rd-mobspawning false` | Pass the vanilla predicate through unchanged. This does **not** disable spawning. |
| `/rd-mobspawning density 0.5` | Set a target multiplier from 0.10 to 4.00, rounded to hundredths. 1.0 is the reference and 2.0 doubles the target before clamping. |
| `/rd-mobspawning reset` | Restore the installed build's enabled state and multiplier. |

The multiplier is inert while disabled. Existing mobs are never culled. Local caps depend on island size, floor and headroom samples, cave context and biome. The maximum is still binding. Difficulty, gamerules, light, vanilla caps and the original predicate remain authoritative. No extra spawn attempts are created. Spawners, raids, passive and aquatic mobs are outside this hook.

Settings are stored as Minecraft SavedData under radiant_isles:mob_regulation in the active dimension. They persist through save and restart. Status compares effective values with build defaults. For reproducible behavior remove legacy JVM properties radiant_isles.hostileMode, hostileDensity, hostileRadius and hostileLocalMax (each prefixed radiant_isles.). Overrides for radius and maximum are process-wide and are not changed by reset.
