# Hydraulic Press Crusher — Phase 1

Native Android Kotlin + Filament PBR, Compose camera HUD and SurfaceView. Static press only. The GLB and studio HDR/KTX are generated from original Python source in CI. No external models or copied branding.

Build: GitHub Actions > Build Phase 1 APK. Pushes to main trigger the workflow. Download the APK artifact after successful build. On Android use Termux and gh CLI; save separate builds under Download/Hydraulic/APK.

Pinned: Filament 1.81.2, AGP 9.2.1, Gradle 9.4.1, Kotlin/Compose compiler 2.4.21, Compose BOM 2025.08.00, JDK 17, compile SDK 37, target 35, min 26, arm64-v8a, OpenGL.
Desktop optional: JDK 17, Android SDK 37, Gradle 9.4.1. Run python3 tools/generate_press.py, bash tools/build-ibl.sh, gradle :app:assembleDebug.

Test installation, full press, reflections/shadows, orbit/pinch, three presets, pause/resume, FPS on POCO M6 5G. 60 FPS is a target, not measured. Gauge and ram static. No physics, objects, effects, audio or recording mode. Procedural machining texture only; detailed fingerprints and wet bed are deferred. Filament renders only; later CPU simulation and fake juice particles/decals.
