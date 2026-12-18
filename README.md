# Boot Animation Studio (v2 — Offline Android APK + Minimal Module)

> **Branch `v2-apk`:** Native Kotlin + Jetpack Compose Android app (`com.bootcreator.studio`, `minSdk = 28`) with an embedded ~12 KB zero-daemon root module (`module/`).

## Features

- **100% Offline Studio:** Import videos, GIFs, images, or existing `bootanimation.zip` files; combine multiple sources; trim markers (Intro / Loop / Outro) or Advanced Parts; adjust framing/crop; add text & image overlay layers; generate `audio.wav` boot sound; save/open `.basproject` files; Undo/Redo and autosave.
- **Zero-Daemon Minimal Module (~12 KB):** Automatically embedded inside the APK (`assets/module/bas_module.zip`), installed with 1 tap via Magisk, KernelSU, or APatch, and consuming **0 MB RAM** in the background.
- **Device Control & Test Lab:** Apply animations directly, pull original or current animations from the phone, restore stock animation, rescan paths, and preview animations live on-screen for 15 seconds without rebooting.
- **Library & Automation:** Local applied History, Playlists with deduplicated SHA-256 object storage, automatic Boot Rotation (Sequential / Random / Shuffle), Boot Queue, Next-boot override, and Completed Boot Activity.
- **Device Intelligence, Health & Self-Updater:** Hardware/ROM compatibility probes (including Samsung `.qmg` detection), safe cleanup, diagnostics export, 8 languages, and a unified HTTPS + SHA-256 self-updater for both the APK and minimal module.

## Local Build

```bash
./gradlew packageModule
./gradlew testDebugUnitTest
./gradlew :app:assembleDebug
```

## Release Keystore Setup (GitHub Secrets)

Generate a dedicated release keystore once on your computer (never commit the `.jks` file):

```bash
keytool -genkeypair -v -keystore bas-release.jks -keyalg RSA -keysize 2048 -validity 10000 -alias bas -storetype PKCS12
base64 -w0 bas-release.jks
```

Add these 4 repository secrets under **Settings → Secrets and variables → Actions**:
- `KEYSTORE_BASE64` — base64 output of `bas-release.jks`
- `KEYSTORE_PASSWORD` — keystore password
- `KEY_ALIAS` — `bas`
- `KEY_PASSWORD` — key password
