# Build and troubleshoot

Install [JDK 25](https://adoptium.net/temurin/releases/?version=25) and point JAVA_HOME and PATH to it. Verify java -version and javac -version. Extract the whole ZIP to a writable folder. Do not start a script inside an archive viewer. No administrator access, global Gradle or separate core mod is required.

Double-click BUILD-WINDOWS.bat or run sh BUILD-LINUX.sh / sh BUILD-MACOS.sh. Choose vanilla or chocolate. First use needs network access to Gradle, Mojang and Fabric/Maven repositories. The script runs the Wrapper, verifies the task result and exports a new file to output/. Logs: build-vanilla.log or build-chocolate.log.

## Terminal

From the repository root, prefix these tasks with ./gradlew (Windows: .\gradlew.bat).

| Task | Result |
|---|---|
| validateConfiguration | Resolve and validate both edition profiles |
| buildVanilla / buildChocolate | Compile and inspect one standalone JAR |
| buildAllEditions | Both verified JARs under build/libs |
| check | Configuration failure cases, production terrain checks, site checks and JAR inspection |
| sourceArchive | Clean unified ZIP under build/distributions |
| clean | Remove Gradle outputs; manually exported output/ is separate |

For example: `./gradlew clean buildAllEditions check sourceArchive`. Use a fresh checkout for release artifacts. An older local JAR is not proof of success. Look for BUILD SUCCESSFUL and the verified filename.

Default development builds use Loom. For restricted CI with **already resolved**, matching unobfuscated dependencies only, append `-PresolvedLibraries=/absolute/path/to/dependencies --offline`. This explicitly uses the Java plugin without Loom and requires a cached Wrapper plus three folders: server/ (server-26.3.jar and all extracted server libraries including gson-2.14.0.jar), lib/ (Fabric Loader 0.20.1, ASM, Mixin and MixinExtras), api/ (extracted modules of Fabric API 0.168.0+26.3). No libraries are bundled or redistributed. Do not substitute other versions.

## Troubleshooting

- Missing wrapper or classes: extract the complete ZIP again. Use sh gradlew if executable bits were lost.
- Wrong JVM: check JAVA_HOME as well as PATH and restart the terminal.
- Cannot resolve plugins or dependencies: check network, proxy and trusted certificates. A sandbox that forbids Unix sockets can prevent Loom initialization. Use a standard local JDK environment.
- Invalid setting: read the reported ID; use the matching profile, type and bounds. Do not edit the schema to bypass validation.
- Unsupported version: install the exact toolchain in compatibility/targets.json.
- Compile or verification error: stop, keep the previous working mod and share the first failed task and sanitized build log. Do not install a partial file.
- Install one edition with matching Fabric API, Loader and Minecraft on server and clients. Choose the Radianite floating-islands preset in a fresh world.
