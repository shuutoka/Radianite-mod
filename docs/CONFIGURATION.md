# Build profiles

The machine-readable catalog is config/schema/settings.json. Filter settings by editions and minecraft, then merge overrides[edition] over each entry. IDs are stable localization keys; use displayName and description as English fallbacks. Category, subcategory, units, bounds, step, options, advanced flag, warnings and requires inform controls. Requires lists activation hints, not rules to delete inactive values. Cross-setting restrictions remain authoritative in Prepare.java.

Profile format 1 is a sparse override of the defaults for one exact source version. Copy config/presets/vanilla.json to my.json and change parameters, for example:

```json
{"name":"Lower density","format":1,"edition":"vanilla","sourceVersion":"0.5.18","minecraft":"26.3","schemaVersion":1,"parameters":{"villages.density":90}}
```

Use `./gradlew buildVanilla -PvanillaProfile=my.json` or `./gradlew buildChocolate -PchocolateProfile=my.json` with the corresponding profile. Changes are packaged into the mod JAR and loaded immutably, not hot-reloaded. Default values produce official configuration identity; changed settings add -mc26.3-custom- and a fingerprint prefix. This designation is not a signature. Inspect radianite-build.json and radianite-config.json inside the JAR. The source revision is a SHA-256 digest of selected source and build inputs independent of profile overrides and prose. The existing world key remains independent of non-terrain settings as before.

Unknown, duplicated, stale, out-of-range and cross-edition entries fail validation. For migration, keep the original file, copy the new default, review every old override against the current catalog and transfer only confirmed equivalents. Revalidate before building. No implicit renames or dropped values. Schema 1 uses booleans, integers and enums. Values.java additionally supports decimal (min/max/step), range (ordered numeric pair), list (items descriptor) and object (fields map) for future consumers. No unused experimental controls are exposed.

Use new worlds for changed world profiles. Keep matching profiles across clients and servers; retain the exact source revision and profile to reproduce a custom build.

The Web Builder reads config/schema/settings.json, applies edition overrides, renders settings by category and type, and exports the same sparse profile format. Add implemented settings to that schema and the compiler/source together; defaults are fingerprint-checked. Cross-field constraints are checked in the UI and again by the Gradle profile compiler. Browser storage is local; export profiles for durable backups. Older/unknown formats require explicit migration.

## Browser Forge (V2.2)
Minecraft 26.3 qualified bases load immutable, JAR-packaged tuning at initialization; the browser emits the same data/registry resources as the Java compiler. The source kit still uses the same Gradle task. External config files are not supported. Use a new world for changed world-generation profiles.
