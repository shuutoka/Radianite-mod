# Hostile mob commands
Use either `/radianite mobspawning` or `/rd-mobspawning` followed by one action below. Requires gamemaster permission (typically operator level 2 or cheats) in a Radianite dimension. Server-side Brigadier arguments and suggestions. Changes apply immediately to future attempts and save per dimension; the JAR stays unchanged.

| Action | Behavior |
|---|---|
| status | Display active and selected mode, adaptive density, altitude zones, limits and overrides. |
| mode vanilla / false | Suspend regulation; monsters can still spawn. |
| mode adaptive / mode local_cap | Select and enable one mode. |
| true | Resume the selected non-vanilla mode. |
| density 0.65 | Store a 0.10–4.00 multiplier to two decimals. Only adaptive uses it. |
| reset | Restore all installed defaults. |
| chunk true / chunklimit 4 | Toggle destination chunk check or set 1–128. |
| verticalradius 0 | 0 = full regulated column; 1–128 = ±Y distance. |
| proximity true / proximitylimit 6 / radius 24 | Toggle, set maximum 1–128, or sphere radius 1–64. |
| altitude true / miny -60 / maxy 108 | Enable zoning or set inclusive bounds within the dimension. Off means regulate all heights. |
| regulatebelow false / regulatecentral true / regulateabove false | Independent flags. |
| replenishment true / budget 6 / budgetradius 40 / windowticks 2400 | Toggle successful arrival limit, set count 1–128, radius 1–64 or duration 20–12000 ticks. |

Slashes within the table separate commands. Each toggle accepts true or false. Example: `/rd-mobspawning regulateabove true`. Status and density preserve recent arrival history. Other changes and restarting clear history but do not delete mobs. See COMPATIBILITY.md for legacy saves.
