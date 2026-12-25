# Changelog

## v2.0.0

Boot Animation Studio is now a standalone offline Android app with the companion root module built right in.

### What's New

- **Full Offline Studio on Android:** Import videos, GIFs, images, or existing `bootanimation.zip` files, combine multiple sources, set Intro / Loop / Outro markers, or configure Advanced Parts with repeat counts, pauses, source selection, and per-part background colors.
- **Layers & Keyframes:** Add multiline text and image overlays with custom fonts, sizes, alignment, colors, layer ordering, and keyframe animations with easing curves.
- **Boot Audio Support:** Attach audio from your video or external audio files per section or per part, with fade-in/fade-out, fade curves (Linear, Smooth, Exponential), and gain control.
- **Export & Optimization:** Export `bootanimation.zip`, standalone flashable Magisk/KernelSU/APatch modules, `.mp4` videos (video-only), or `.basproject` project files. Includes saved export profiles, automatic size optimizer, and device compatibility checks.
- **Zero-Daemon Built-in Module:** Installs in one tap from the app on Magisk, KernelSU, or APatch and uses 0 MB RAM in the background. No more background HTTP server needed.
- **Device Control & Test Lab:** Apply animations directly, preview live on screen without rebooting, pull your current or stock animation into the Studio, rescan paths, and restore stock anytime.
- **Library & Automation:** Applied animation history, playlists, Next Boot card and override, Boot Queue, and automatic Boot Rotation (Sequential, Random, Shuffle).
- **Theme, Onboarding & Languages:** First-launch setup with optional Root choice, Light / Dark / System themes, Material You dynamic colors, 8 languages, built-in updater, and a quick Report an Issue button in Settings.

### Upgrading from v1.5

- History, playlists, backups, and saved boot animation paths are preserved automatically.
- The legacy v1.5 companion module code remains archived on the `legacy-v1.5` branch.