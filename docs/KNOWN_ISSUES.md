# Limits

- Custom profile builds require a rebuild, not an in-game reload. Do not switch edition or terrain settings in an existing world without a backup.
- Village expansion is terrain dependent. Large islands may retain small settlements.
- Structure and mod compatibility depends on active data packs and target-specific mixins. The dedicated-server tests cannot establish client rendering or shader support.
- Loom probes Unix sockets during initialization. Sandboxes that forbid them may require a regular workstation or an already resolved classpath. See BUILDING.md.
- The visual Builder and additional Minecraft targets are planned, not included.

- 26.2 and 26.4 compatibility probes fail Java compilation. No usable ports are included.
- The advanced Builder uses the baseline schema for unsupported attempts; these targets can require source changes.
- The public Loom path needs a machine that permits local Unix sockets. Offline resolved-dependency validation is not a substitute for testing Loom on a normal runner.
- PWA caching covers the editor and metadata, not Minecraft/Gradle dependency downloads or the entire source ZIP. French translation is not implemented.
