# Supported target

The machine-readable matrix in compatibility/targets.json is the target inventory. Only Minecraft Java 26.3 is official. Use Java 25, Loader 0.20.1, Fabric API 0.168.0+26.3 and Loom 1.18.4. The 26.3 classes are unobfuscated; there is no separate Yarn mapping layer. The runtime dependency predicates are retained, not an assurance of compatibility with other releases.

Official means an owner-approved target. Experimental requires a real adapter and build configuration but lacks owner gameplay approval. Unsupported means no validated implementation. 26.2 and 26.4 are unsupported. No custom target switch enables unsupported builds. Future experimental exports must use separate names and warn of failed compilation, crashes, missing mechanics, terrain errors, modpack conflicts and save corruption. Always test copies of worlds.

The code that consumes Minecraft registries, density functions, structures, features, mob caps and entity components must be checked against each target. See [external biomes](EXTERNAL-BIOMES.md). Do not combine Radianite editions or assume a second preset or dimension replacement will compose automatically.
