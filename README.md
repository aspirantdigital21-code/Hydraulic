# Hydraulic Press Crusher — Phase 6

Native Kotlin + Filament 1.75.0 PBR / Compose. Build 008 is the Phase 2 baseline. Pinned AGP 8.13.2, Gradle 8.13, Kotlin 2.3.21, Compose BOM 2025.08.00, Java 17, compile SDK 36, target 35, min 26, arm64-v8a OpenGL. Newer Filament releases require unavailable SDK 37.

Phase 3: independent Crushable interface and SodaCan force response, procedural GLB with original RAM COLA label, aluminium rim, pull tab and 4 vertex morph targets (elastic, buckle/folds, crumpled, fully flattened). CPU calculates displacement, load, buckling, plastic set and morph weights; Filament interpolates authored mesh positions and normals. Not FEM, no tearing, self-contact, fluid or fragments; intact empty can only. Can is intentionally an enlarged 560 mm prop for the press framing, not physical beverage-can scale. Retract keeps plastic folds; reset/spawn replaces can. Test block and empty mode retained. Object picker in settings.

GitHub Actions compiles, runs JUnit simulation tests, generates press and can GLB plus KTX, verifies APK contents and signature, uploads numbered APK and SHA256SUMS. Artifact: HydraulicPress-Phase3-debug. Use gh CLI on phone and Download/Hydraulic/APK/Build_NNN. Debug signing may differ across runs; uninstall old app if Android reports signature mismatch (removes app data). No stable signing yet.

Optional desktop: JDK 17, SDK 36, Gradle 8.13; run python3 tools/generate_press.py, python3 tools/generate_can.py, bash tools/build-ibl.sh, gradle :app:testDebugUnitTest :app:assembleDebug.

Test appearance, progressive folds, buckling haptic, force cap, hold, retraction with persistent folds, reset, object spawn/clear, block regression, camera and FPS. Glass/fruit/debris systems/audio/recording mode are later phases.

Phase 3 device feedback: circumferential UV reversed to correct mirrored label. Can can now compress to 98.5% of original height, leaving 8.4 mm at full force and about 10 mm at default 160 kN; steel faces intentionally do not intersect. Additional densification tests cover the residual gap.

Build 012 visual feedback: final can morph spreads painted sidewall outward beyond the silver lid into an irregular folded sheet. Mechanical clearance and force curve are unchanged. Geometry checks enforce a visible projected label area, positive bed clearance and a radius within the platen footprint. The final shape is artistic, not a self-contact simulation.

## Phase 4 — empty glass bottle
Build 012 can fix retained. Default object is a green glass bottle, with a capped 48-shard and 16-dust-particle CPU simulation. Fracture is threshold based, not FEM. Collision uses approximate particle radii, anvil, bed, floor and moving ram plane; no shard-shard collision. Glass is a translucent PBR approximation, not ray-traced refraction. Clear debris preserves fracture state; reset or spawn restores the bottle. Artifact: HydraulicPress-Phase4-debug. Run python3 tools/generate_glass.py before desktop assemble. No fruit, juice, audio or recording polish yet.

## Phase 5 — fruit
Watermelon and orange with procedural PBR skins, reversible volume-preserving squash before rupture, permanent crushed flesh/rind mesh after rupture, ballistic juice and pulp, persistent wet surface patches. CPU approximations, no fluid solver, no FEM or real wet reflections. Default watermelon. Artifact HydraulicPress-Phase5-debug. Run python3 tools/generate_fruit.py for optional desktop build. Earlier objects and can fixes retained. Audio, recording and final performance polish remain Phase 6.

## Phase 6 — visual and audio overhaul
Procedural 512px steel/paint micro-normal, roughness and albedo maps, hardware and workshop detail, revised HDR lighting with 256px IBL, half-resolution ambient occlusion, FXAA, dynamic resolution (Quality/Performance), bloom and subtle vignette. Fruit uses 1024px textured skin with normal maps, disconnected irregular flesh/rind sections and directional variable-sized juice spray. Original synthesized Foley WAV via SoundPool, motor loop and contact/fracture/relief events. FPS estimates count successful rendered frames. Clean view hides app HUD and system bars; double-tap press/hold, long press or Back restores HUD, then retract/reset. Use Android screen recorder; no built-in encoder. Still procedural PBR and approximation, not photogrammetry, FEM, fluid simulation or verified photorealism. 60 FPS is a target, not measured on device. Artifact HydraulicPress-Phase6-debug. Generate audio with python3 tools/generate_audio.py for desktop builds.

## Build 016 — external realistic assets
CC0 sources: Poly Haven machine_shop_02 HDR photography and blue_metal_plate photographic material; Mint whole-watermelon and navel-orange (AI-generated textured meshes, NOT photogrammetry). Source URLs in tools/fetch_real_assets.py; fetch and validate on CI, no network in app. Fruit importer normalizes meshes and builds actual nonlinear vertex morphs for pre-rupture contact. Post-rupture fragments remain approximate. Performance mode default, reduced shadow size, optional quality effects. No claim of photorealism until device verification. Artifact HydraulicPress-Realism-debug. 

Build 018: imported fruit shell is partitioned into irregular radial fracture groups, with exposed flesh cut surfaces and three progressive vertex deformation targets after rupture. Not a physically solved fracture: triangle sector boundaries and cut caps are approximations. Revised stepped pressing head and straight-wall anvil retain contact dimensions; closer low-angle camera. No claim of photorealism or phone performance without testing.
