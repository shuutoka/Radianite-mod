# Radianite Chocolate 0.9.2 — Living Villages

## Changes

- Add independent chicken molting and Fortune wheat yields. Share worksite supplies, timers and persistent villager state. Add golem repairs, Master Cleric regeneration, animal care, trade buffs and Armorer protection.
- Add close-range defensive throws, Librarian guardians and Nitwit snow golems. Only the Radianite Overworld enables these abilities. No Vanilla edition changes.
- Edit gameplay in radianite-config.json and rebuild. CONFIGURATION.md includes key names, ranges and defaults. The old Cleric stock fields remain readable.

## Focused checks

Java 25, Minecraft 26.3, Fabric Loader 0.20.1 and Fabric API 0.168.0+26.3. Compiled with the project profile generator, javac and jar directly. Offline dedicated server with an external test harness, seed 1. The harness is not shipped. Tests used controlled positions, calls and entity ticks rather than extended play.

- Adult chicken: 9,794 ticks sampled; forcing one remaining tick produced one feather. Mature wheat: 40 rolls per tool and tier. Iron hoes and axes yielded 1, 1–2, 1–3 and 1–4 wheat; the pickaxe stayed at one.
- Shepherd and Leatherworker: 10,000 growth ticks became 9,000. A second worker left the same animal at 9,000.
- Weaponsmith: iron golem 10 → 35 HP. Master Cleric: one splash, Regeneration II, 10 → 13 HP after 55 ticks. Both retained stock 2 and deadline 713 after entity serialization at tick 113. Calling the work handler with the assigned station restored 3. No extra healing hook.
- Repeated completed-trade callbacks at levels 1/4/5: Haste I for 10/30/90 seconds, Luck I for 10/30/300 seconds and map Speed I/I/II for 120/120/240 seconds. Effect durations checked, not probability distributions.
- Armorer: 3/5/6/8/8 armor points as rank changed; no armor dropped on death. A transient marker armor stand displays the chestplate. The wearer receives the item's actual attribute modifiers, not a removable chest inventory item.
- Fletcher/Mason/Butcher: blocked by an intervening villager, then dealt 2/1/7 HP to a pillager. Master spirit book: 1 HP and 80 fire ticks. All five auras checked against a zombie threat. Summon timer 240 ticks; saved and restored count 1 with unchanged deadline. Simulated expiry and owner removal both dismissed the spirit.
- Nitwit: one snow golem across 350 forced damage events. After server restart, the saved deadline remained 1900 and 350 calls to the summon handler bypassing the timer yielded no additional golem.
- Ordinary preset control: no feather timer, bonus wheat, accelerated growth, repairs, healing, armor, defensive throws, summons or trade buffs in corresponding scenarios.

## Remaining checks and limits

No graphical client run. Check the armor overlay during walking and sleeping, guardian translucency and projectile appearance in game. The invisible glowing guardian uses the client's friendly-invisibility rendering path. AI queries are staggered, so actions may lag deadlines by up to one scan interval. Normal job schedules, daily quota rollover, all terrain conditions, knockback travel distances and long-term balance were not exhaustively tested. A snow golem removed externally without a death event can leave a stale ownership lock. No external mod campaign or world generation benchmark was run.
