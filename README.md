# Hydraulic Press Crusher — Phase 2

Native Kotlin, Filament 1.75.0 PBR and Compose, based on device-tested Build 007.
SDK 36 / target 35 / min 26, AGP 8.13.2, Gradle 8.13, Kotlin 2.3.21, Compose BOM 2025.08.00, JDK 17, arm64-v8a / OpenGL. Filament 1.75.0 retained because newer releases require unavailable SDK 37.

Phase 2: CPU quasi-static hydraulic simulation, toggle press/hold, smooth retract, reset, force and speed sliders, live bar/psi/kN/metric tons/stroke, animated needle, extending rod, reversible calibration spring block, contact haptics and short camera shake. Empty travel is limited to 640 mm. Effective piston area 0.008 m²; maximum 240 kN/300 bar. The spring block is a test model, not real material deformation or fluid dynamics. No can, glass, fruit, shards, juice, audio or recording mode yet.

GitHub Actions builds numbered APK and SHA256SUMS. CI runs hydraulic unit tests, validates assets and verifies APK signature. Download artifact HydraulicPress-Phase2-debug to Download/Hydraulic/APK/Build_NNN using gh. Debug signing key can change across runners: if Android reports signature mismatch, uninstall old app before installing new (app data will be removed).

Optional desktop: JDK 17, Android SDK 36, Gradle 8.13, Python 3, compatible Linux cmgen or Docker. Run python3 tools/generate_press.py, bash tools/build-ibl.sh, gradle :app:testDebugUnitTest :app:assembleDebug.

Device tests: press/hold/retract/reset, gauge and numeric agreement, force relief, block spawn/clear, empty stop, camera gestures, haptics, pause/resume and frame rate. No 60fps guarantee until measured.
