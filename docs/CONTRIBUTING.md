# Repository guide

Keep code, configuration and documentation in English. See LICENSE before redistribution.

- core/src contains ordinary shared Java, resources and standalone tests. editions/<edition>/src contains additions and complete edition-specific asset or mixin descriptors. Each subproject compiles the core directly.
- core/variants contains ten Java templates for the few classes with interleaved implementation differences. Only the exact whole-line markers `// @only vanilla`, `// @only chocolate` and `// @end` are supported. No nesting. Prefer ordinary Java files for new logic. Inspect the generated sources under editions/<edition>/build/generated/radianite; never edit generated files.
- build-tools/compiler validates profiles, preserves the save key and emits BuildTuning plus registry resources. Reference fingerprints lock defaults; change them only after explicit schema and migration review. The optional maintenance tool regenerates footprint data from an owner-provided Minecraft JAR; no game files are distributed.
- Before a change, run the Wrapper tasks check and sourceArchive. Review both JARs, extract the archive to a clean folder and rebuild. Verify a fresh and a saved world, plus a regular Minecraft preset.
- New editions require an explicit subproject, compatibility entry, version, edition files, profile, compiler rules and isolation tests. No Cinnamon code is included.
- For a static Builder, pin a source revision, filter the catalog, localize by ID, export sparse overrides and package the entire revision with its wrapper and instructions. Do not put credentials in kits. The local machine, not GitHub Pages, performs compilation.
