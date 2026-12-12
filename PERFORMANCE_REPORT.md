# Performance · release candidate

Local Linux sandbox, JDK 25, Minecraft 26.3, Loader 0.20.1 and API 0.168.0+26.3 only. Two fresh worlds per version, seed 42, radiant_isles:floating_islands, dedicated offline loopback, 2 active JVM processors, 1250 MiB maximum heap, view and simulation distances 3. Force-load X/Z 384..415 (four chunks), poll the first column about once a second, sprint 200 ticks with no players. RSS is process high-water at the sprint sample, not live heap. Order reversed on pass two.

| Version / pass | Server Done (s) | Ready (s) | Peak RSS (KiB) | Sprint ms/tick |
|---|---:|---:|---:|---:|
| 0.5.7 / 1 | 0.288 | 7.099 | 625688 | 0.31 |
| 0.5.8 / 1 | 0.390 | 8.189 | 775868 | 0.37 |
| 0.5.8 / 2 | 0.366 | 8.265 | 735848 | 0.31 |
| 0.5.7 / 2 | 0.334 | 7.303 | 662892 | 0.27 |

Readiness averaged 7.201 vs 8.227 s (+1.026 s); peak RSS averaged 644290 vs 755858 KiB (+17.3%); empty sprint averaged 0.29 vs 0.34 ms. **No measured server speedup.** Treat these higher candidate measurements as a regression risk. Polling resolution, JIT, garbage collection and shared CPU, including overlapping test processes, limit attribution. Done is Minecraft’s own startup interval, not total JVM launch time. No long exploration, multiplayer or comparable locate timing.

The five-seed index check took 6685.2 ms cold and 9.4 ms warm; the historical 0.5.7 log recorded 6812.0 and 12.2 ms. Separate runs and machines are not controlled. The structural reduction in enum copies and redundant profile lookups should be evaluated separately from server memory. Repeat on an idle host with a fixed heap, GC logging, multiple seeds and connected players before promotion.
