# Radianite site V2.1 — Explore & Forge

This website is still deployed as plain static files using the existing GitHub Pages workflow.
No Node build or new frontend dependency is required.

## Preview locally
From the repository root:
```sh
python3 build-tools/web/publish.py --output website/dist
python3 -m http.server 8000 -d website/dist
```
Open http://localhost:8000. Do not open the root website/index.html through file://:
the Forge needs generated metadata. Run the existing regression tests with Node 24:
```sh
node build-tools/web/check.mjs website/dist
```

## Presentation
The first page uses a full-width hero and four scroll-driven scenes, with a sticky
visual backdrop, cross-fades, subtle parallax, reduced-motion support and responsive
layouts. Add actual horizontal screenshots to website/screenshots/ or screenshot(s)/
at the repository root. File stems beginning hero, islands, water, villages, depths,
vanilla or chocolate fill their matching scene. All recognized images appear in the
gallery. The built-in island concept illustration remains clearly labeled until they
are supplied. The publisher copies images to assets/screenshots, without embedding
the full capture collection inside each downloadable source kit.

## Downloads
The home page presents actual published standard JARs in screenshot-backed cards
separate from development versions and custom builds. The optional
`python3 build-tools/web/mirror_releases.py --site website/dist` step fetches
GitHub release metadata and only mirrors assets matching the published SHA-256,
size, embedded mod identity and version. A pre-release is marked as such.
The browser fetches bytes and verifies their digest before enabling Save; if
no verified release can be mirrored, the page links to the real GitHub releases.
Visual feedback, status announcements and optional device vibration accompany real
transfer states. Vibration depends on browser/hardware support.

## Forge
Open `/forge/` from the homepage. Only the central settings panel scrolls; step
indicators, selected configuration and navigation stay in place. Simple mode
presents named options with gameplay impacts (19 cards for Vanilla, 57 for
Chocolate). Each card writes actual schema fields and preserves unrelated
Expert settings. Changing a profile invalidates mismatched precompiled choices.
The original configuration schema, profile format, source integrity checks and
source kit export remain. The Forge starts in simple mode; Expert mode exposes
all available settings for the selected edition. Three preset descriptions and
their exact parameter overrides live in data/forge-presets.json. The default
supported target remains Minecraft 26.3; unsupported targets stay behind a warning.
Source profiles are saved locally and can be exported/imported.

## Precompiled JAR catalog
The current mod compiler generates BuildTuning.java with static final constants
and registry JSON. It does not read an external runtime profile. Modifying
radianite-config.json in a precompiled JAR would not apply all choices reliably.

The updated Pages workflow attempts to compile three preset combinations for each
edition using JDK 25 and the pinned Gradle/Fabric toolchain. After the site
generation, build-tools/web/build_presets.py calls the existing verified Gradle
tasks, checks the JAR embedded profile, source revision, target, version and required
entries, and publishes a same-origin JAR catalog with a SHA-256 per artifact.
The Forge offers a direct download only for a matching exact configuration.
The preset archive is not a guarantee of gameplay compatibility. If the optional
compilation step does not succeed, the site still offers the existing source-kit
download. Arbitrary configuration profiles are not silently substituted.

This catalog approach uses free/static hosting with build-time cost on GitHub
Actions. A genuinely arbitrary on-demand JAR service requires either a backend
with constrained build jobs, quotas and authentication or a carefully tested
mod architecture transition to non-inlined profile data plus deterministic
resource generation. Neither broader approach is implemented here.
