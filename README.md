# PULSE Browser — Android MVP

PULSE is a minimalist Android browser prototype built with native Kotlin + Android WebView. The project is intentionally generated so the owner does not need to write code manually.

## Included in v1.0
- WebView browsing with address/search bar (Google search for plain text)
- Back, forward, home, reload
- Basic multi-tab support (new, switch, close)
- Local bookmarks and recent URL history
- DownloadManager integration
- Safe Browsing enabled; file/content access disabled by default
- Minimalist PULSE start page

## Build an APK without editing code
1. Create a GitHub repository named `pulse-browser`.
2. Upload the contents of this ZIP to the repository root (not the ZIP itself).
3. Open the repository's **Actions** tab and run **Build PULSE APK** (or push to `main`).
4. Open the completed workflow run and download the `PULSE-debug-apk` artifact.
5. Extract the artifact and install `app-debug.apk` on an Android device. Android may ask you to allow installation from that source.

The included GitHub Actions workflow installs Gradle and builds the APK automatically. A debug APK is for testing; public Play Store release needs a signed release build and privacy-policy review.

## Known MVP limitations
- This first build is a functional foundation, not a production-ready Chrome replacement.
- Private browsing, robust history/bookmark screens, ad/tracker blocking, sync, and AI assistant are not implemented yet.
- Some websites may restrict embedding or behave differently in Android WebView.
- Downloads use Android's public Downloads folder and system notification.
- App name is PULSE; package id is `com.pulse.browser`.

## Technical stack
- Kotlin
- Android WebView
- Android Gradle Plugin 8.7.3
- Kotlin Android plugin 2.0.21
- compileSdk 35 / minSdk 24 / targetSdk 35
