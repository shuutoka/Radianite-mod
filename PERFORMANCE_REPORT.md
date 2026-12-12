# 0.5.9 RC performance
Dedicated offline Fabric, seed 42, fresh saves, two active processors, 1250 MiB heap, view and simulation 3. Force-load 384 384 through 415 415, poll the first position about once a second, then sprint 200 ticks without players. One trial each.

|Build|Server Done|Loaded signal|Sprint ms/tick|Peak RSS KiB|
|---|---:|---:|---:|---:|
|0.5.8|0.319 s|7152 ms|0.37|711384|
|0.5.9|0.353 s|7268 ms|0.38|640476|

Polling error exceeds the observed load difference. These idle ticks do not measure monster spawning. Index test: 45 regions, 7066.4 ms cold, 10.9 ms warm. Accelerated seed 1 removal loop including test overhead: vanilla 977 ms, adaptive 1245 ms, live 1560 ms, budget 1220 ms. Different accepted counts change subsequent work; these are not per-spawn timings. No claim of production TPS equivalence. Local mode uses bounded loaded AABB queries instead of the adaptive terrain sampling; actual cost depends on entity density and configured radius.
