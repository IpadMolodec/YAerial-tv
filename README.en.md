# Yaerial TV

**A customizable home screen for Android TV.**

Yaerial TV is an independent launcher fork based on the open-source [Aerial TV project](https://github.com/pengchujin/aerial-tv). It is being redesigned with a distinct interface, navigation and personalization options.

## Current direction

- App feed with configurable tile count and tile shapes.
- Left-side navigation panel that can be hidden.
- TV-remote-friendly focus and D-pad navigation.
- Wallpaper and screensaver personalization.
- No required account or advertising.

Features and device compatibility are still being developed. The current build may not include every item on the roadmap.

## Build

Requirements: JDK 17 and Android SDK 36.

```bash
./gradlew :app:assembleStandardDebug
```

The standard build is the normal Android TV launcher. The application ID remains `app.yaerial.tv` so updates can be installed over previous Yaerial TV builds.

## Project

- Repository: https://github.com/IpadMolodec/YAerial-tv
- Upstream source: https://github.com/pengchujin/aerial-tv
- License: MIT (see [LICENSE](LICENSE))

Yaerial TV is an independent project and is not affiliated with Apple or the upstream project's maintainers.
