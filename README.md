# Hydraulic Press Crusher — Phase 1

Native Android Kotlin + Filament PBR, Compose camera HUD and SurfaceView. Static press only. The GLB and studio HDR/KTX are generated from original Python source in CI. No external models or copied branding.

Build: GitHub Actions > Build Phase 1 APK. Pushes to main trigger the workflow. Download the APK artifact after successful build. On Android use Termux and gh CLI; save separate builds under Download/Hydraulic/APK.

Pinned: Filament 1.75.0, AGP 8.13.2, Gradle 8.13, Kotlin/Compose compiler 2.3.21, Compose BOM 2025.08.00, JDK 17, compile SDK 36, target 35, min 26, arm64-v8a, OpenGL.
Desktop optional: JDK 17, Android SDK 36, Gradle 8.13. Run python3 tools/generate_press.py, bash tools/build-ibl.sh, gradle :app:assembleDebug.

Test installation, full press, reflections/shadows, orbit/pinch, three presets, pause/resume, FPS on POCO M6 5G. 60 FPS is a target, not measured. Gauge and ram static. No physics, objects, effects, audio or recording mode. Procedural machining texture only; detailed fingerprints and wet bed are deferred. Filament renders only; later CPU simulation and fake juice particles/decals.

Filament 1.75.0 uses compile SDK 34 upstream; SDK 37 required by 1.76.0 and later checked releases was unavailable in CI run 5.
