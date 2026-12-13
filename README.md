# Motion Lab (Android)

Native Kotlin & Jetpack Compose rewrite of **Motion Lab** — a curated UI/motion component catalogue, interactive workshop, 1:1 Studio board editor, and spring physics workbench.

## Architecture & Features

- **Catalogue**: Browses bundled registry entries across `beUI`, `Bencho`, `blocks.so`, and `React Bits` with search, brand chips, live-demo filtering, category chips, and thumbnail previews.
- **True 1:1 Stage**: Renders blocks at declared design widths (e.g. `520dp`–`860dp`) inside a horizontal scroll stage with a disappearing right-edge swipe hint and zero shrink-scaling.
- **Interactive Workshops**: Play/pause autoplay, speed multipliers (`0.5x`, `1x`, `2x`), frame stepping, live scrub slider, and tabs for **Physics**, **Source**, and **Spec** (install commands, dependencies, rebuild brief).
- **Studio Board Editor**: Compose and reorder stacked blocks, override stage widths (`Default`, `375dp`, `768dp`, `1280dp`), customize block tokens (`accentHex`, `radiusDp`, `leading`) and piece overrides (`p1`/`p2`), persisted via Jetpack DataStore, and export deterministic `index.html` + `block.css` + `motionlab.block.json` bundles (`.zip` or single-file `.html`) to Downloads.
- **Spring Physics Lab**: Semi-implicit Euler damped spring solver (`600 Hz`, 20-point CSS `linear()` output) with live curve plotting and spring-vs-ease comparison track.

## Tech Stack

- Kotlin + Jetpack Compose + Material 3
- Navigation Compose & Jetpack DataStore Preferences
-Bundled `Plus Jakarta Sans` and `JetBrains Mono` typography
