# Known issues

- Rare fragments along ocean rims remain under investigation. Supply the seed, exact XYZ, targeted block ID, mod list and a screenshot from newly generated chunks, ideally with and without decorations.
- Cold structure location can be slow, especially with external villages. Not all features handle stacked surfaces.
- Extreme profiles can be sparse or expensive. The large-only test accepted only 2–5 islands including spawn per sampled central region.
- The Gradle distribution was unreachable in the build environment. The release JAR was built and run with the JDK and cached dependencies. Client UX, multiplayer load and a complete survival run are pending.

- Existing chunks are left intact. One isolated stone remained at 1710 87 858 in the ocean scan.
- Spawn checks apply at admission. Movement, passengers and intersecting neighborhoods can produce higher counts. High islands are unrestricted by default; vertical overlap shares chunk capacity unless verticalradius is positive.
- Guardrails are deliberately omitted at narrow approaches. Full bridge traversal and external pack behavior need gameplay checks.
