# Boot Animation Studio

Create, edit, test, and manage custom Android boot animations directly on your phone — 100% offline.

Starting with v2.0, Boot Animation Studio is a full Android app with the companion Magisk/KernelSU/APatch module built right inside it. You can use the Studio even without root to export boot animations, or enable root to install and manage them directly on your device.

## Features

- Create boot animations offline from videos, GIFs, images, or existing `bootanimation.zip` files.
- Combine multiple clips, trim Intro / Loop / Outro markers, or switch to Advanced Parts with custom repeat counts, pauses, and background colors.
- Add text and image overlay layers with custom fonts, colors, keyframes, and easing curves.
- Add custom boot sound (`audio.wav`) with fade-in, fade-out, fade curves, and volume gain.
- Adjust framing/crop, simulate how your boot animation will play, and optimize file size automatically.
- Automatically detects your phone's boot animation path and native screen resolution.
- Pull your original or current boot animation straight from your phone to edit it.
- Preview animations live on your screen without rebooting (Test Lab).
- Keep a history of applied animations, organize playlists, schedule your next boot, or rotate animations automatically on every reboot.
- Restore your stock boot animation at any time with a single tap.
- Supports Material You dynamic colors, Light / Dark / System themes, and 8 languages.
- And much more!

## Requirements

1. **Android 9 (Pie) or higher**

2. **Root Access (Optional)**
   - Root (Magisk, KernelSU, or APatch) is only needed to apply, preview, pull, or rotate boot animations directly on your device.
   - Without root, you can still use the full Studio and export `bootanimation.zip`, standalone flashable modules, or `.mp4` videos.

3. **Your system must support standard `.zip` boot animations.**
   > **Note:** Stock Samsung devices use a proprietary `.qmg` format and are **NOT** supported unless you are running a Custom ROM or GSI.

## Installation & Usage

1. Download the latest `BootAnimationStudio-vX.X.X.apk` from the **[Releases](../../releases)** tab.
2. Install and open the app on your phone.
3. On the welcome screen, choose whether you want to use Root or continue without Root (you can change this anytime later).
4. If you have Root, tap to install the built-in companion module and reboot your device once.
5. Start creating in the **Studio** tab, or pull your phone's current animation to edit it!

## Upgrading from v1.5

If you used the older v1.5 Companion Module with the [Boot Animation Studio Website](https://lumii55.github.io/boot_animation_studio/), v2.0 replaces the background web server with this native app and a lightweight root module that uses zero RAM in the background.

- Your existing history, playlists, backups, and saved paths are kept when upgrading.
- The older v1.5 source code is still available on the `legacy-v1.5` branch.

## Uninstallation

To restore your original boot animation and remove the module, simply tap **Restore Stock** inside the app (or delete the module from Magisk/KernelSU/APatch and reboot), then uninstall the app normally.

## Building from Source

```bash
./gradlew packageModule
./gradlew testDebugUnitTest
./gradlew :app:assembleDebug
```
