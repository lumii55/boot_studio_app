# Boot Animation Studio (v2 — Work in Progress)

> **Branch `v2-apk`:** Native Android APK (Kotlin + Jetpack Compose) + minimal zero-daemon Magisk/KernelSU/APatch module.
> The stable v1.5 companion module remains untouched on `main` until v2.0 is ready.

## Structure

- `app/` — Native Android app UI (Jetpack Compose, offline-first, `applicationId = com.bootcreator.studio`, `minSdk = 28`).
- `core/root/` — Direct root bridge (`libsu`) for Magisk, KernelSU, and APatch.
- `core/archive/` — Safe `bootanimation.zip` (`STORED`), `desc.txt`, standalone Magisk ZIP, and `.basproject` handling.
- `core/media/` — Hardware-accelerated video, GIF, image, composition, and WAV audio engine.
- `core/data/` — Offline local persistence (Room + DataStore).
- `core/updater/` — Unified self-updater for both the APK and minimal module (the only internet-connected part of the app).
- `module/` — Minimal POSIX-shell systemless module (~20 KB, zero background daemon), automatically packaged into `assets/module/bas_module.zip` during every Gradle build.

## Local Build

```bash
./gradlew packageModule
./gradlew :app:assembleDebug
```
