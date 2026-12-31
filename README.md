# Cno.to TV v2 — Android TV WebView wrapper

This update targets Android 16 / API 36, which remains compatible with a device running Android TV OS 14 (API 34). It adds improved D-pad handling for HTML5 video and a conservative built-in third-party ad/tracker host blocklist.

## Build with GitHub Actions
1. Upload/replace the project files in your GitHub repository, preserving the `.github/workflows/build-apk.yml` path.
2. Commit the changes to `main`.
3. Open Actions and run **Build Android TV APK** if it does not start automatically.
4. Download the `cno-to-tv-apk-v2` artifact and extract `app-debug.apk`.

## What's changed
- `compileSdk 36`, `targetSdk 36`, Android Gradle Plugin 8.9.1, Gradle 8.11.1.
- D-pad video actions: Select/OK toggles play/pause; Left/Right seek 10 seconds; Up/Down adjust volume while a visible/full-screen HTML5 video is active.
- MENU or INFO remote key opens app options and D-pad help. Some Chromecast remotes do not expose either key; in that case the app options dialog may not be reachable with the remote.
- Full-screen HTML5 video remains supported through WebChromeClient custom view handling.
- Basic ad/tracker host blocking for common third-party ad domains, pop-up window blocking, and external top-level redirect blocking. Ad blocking can be toggled from the app options menu.

## Important limitations
- The ad blocker is a conservative, built-in domain blocklist, not a full browser-grade filter-list engine. It will not remove first-party ads served from cno.to's own domain, and some third-party ad networks may use new or unlisted domains. It can also interfere with a site's scripts or player if an ad host is required by the site. Turn it off from the app options menu if playback breaks.
- D-pad behavior is best-effort for HTML5 `<video>` players. Custom players, DRM players, canvas-based controls, or video hosted in cross-origin frames may behave differently and may require site-specific tuning.
- Android TV OS 14 is API 34. This app targets API 36 (Android 16) and has minSdk 23, so it is intended to remain installable on Android 14; newer target SDK does not upgrade the Chromecast operating system.
- Debug APK is for sideloading/testing, not Play Store distribution.
- Use only content and services you are authorized to access. The app does not bypass DRM, subscriptions, or access controls.
