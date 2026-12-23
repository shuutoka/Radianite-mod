# Minecraft compatibility

Only 26.3 is official: JDK 25, Loader 0.20.1, Fabric API 0.168.0+26.3, Loom 1.18.4, Wrapper 9.7.1. The source uses unobfuscated names. See compatibility/targets.json for target metadata and test status.

26.2 and 26.4 are available Minecraft releases with Java 25 dependencies, but shared source compilation failed for both. They remain unsupported, not experimental releases. The advanced Builder can prepare a source attempt after explicit acknowledgement, without pretending that an adapter exists. A 26.1 or 1.21.x port requires API and mapping work; ordinary dependency availability is not evidence of compatibility. See compatibility/adapters/README.md.

Successful compilation does not guarantee runtime compatibility, world generation stability, modpack compatibility or save integrity. Unofficial targets are experimental and used at your own risk; back up worlds. Official support is limited to versions approved by the maintainer. Only owner-approved releases should be described as stable. Custom builds on official targets change configuration and may require a new world. Do not combine editions.
