# Radianite site V2.2 — Explore & Forge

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

## Browser Forge — V2.2
The mod's generated BuildTuning class now reads a packaged primitive tuning
resource once, without inlined settings or editable external runtime profiles.
The Forge fetches a SHA-256-pinned, precompiled base for the exact official
Minecraft target and edition. It writes the tuning/resource configuration,
world preset identities, dimension bounds, Chocolate structure sets and template
pools, and Ember providers, then validates the complete JAR's entry contents.
No developer tools, external backend, GitHub token or per-user server build is
needed. The browser caches up to four verified public bases, not profiles.

Publishing: the Pages workflow invokes build-tools/web/build_bases.py after
publish.py. It builds the baseline and compares six generated sample JARs
(default, gameplay-only and mixed world settings per edition) with independent
Gradle output, then runs the generated BuildTuning fields in Java. Only when
all checks succeed are the matching bases advertised. Source ZIP fallback
remains for missing/corrupt bases and unsupported Minecraft targets.
This is new mod code (Vanilla 0.5.18 / Chocolate 0.9.6). No previous-release JAR
is treated as a customizable template. A world-generation change should use a
new world; gameplay-only profile identity continues to be independent of terrain.

For local qualification, use JDK 25 and Node 24, then run:
```sh
python3 build-tools/web/publish.py --output website/dist
python3 build-tools/web/build_bases.py --site website/dist
node build-tools/web/check.mjs website/dist
```
