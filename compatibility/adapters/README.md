# Adapter boundary

The shipped implementation is the shared unobfuscated Fabric 26.3 source under core and editions. The target catalog selects Java, Fabric Loader, Fabric API and the Gradle/Loom toolchain. The generator codec and saved-world identifiers are unchanged. No adapter is registered for 26.2 or 26.4. Unofficial attempts deliberately compile the shared code against the selected dependencies; errors are not bypassed.

For a new adapter, isolate the differing API calls into target-specific Java sources and add those sources to the selected Gradle source set; validate codec registration, density evaluation, structure placement, mixin targets and resource formats. Register the target only after compilation, then mark experimental until runtime and owner approval. Do not copy entire island algorithms.
