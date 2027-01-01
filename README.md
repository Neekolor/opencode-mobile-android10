<div align="center">

# OpenCode Mobile

The OpenCode Android client with its minimum version lowered from Android 13 (API 33) to Android 10 (API 29), forked from [anomalyco/opencode-mobile](https://github.com/anomalyco/opencode-mobile).

![release](https://img.shields.io/github/v/release/Neekolor/opencode-mobile-android10?label=release&color=orange)
![minSdk](https://img.shields.io/badge/minSdk-29-blue)
![license](https://img.shields.io/badge/license-MIT-green)

</div>

> **Disclaimer:** This project is not built by the OpenCode team and is not affiliated with them in any way.

| Folder | What | Stack |
| --- | --- | --- |
| [android/](android/) | OpenCode for Android, minSdk 29 | Kotlin, Jetpack Compose, Gradle |
| [relay/](relay/) | Notify relay: completion callbacks to APNs and FCM | Cloudflare Worker, Bun |
| [packages/voice-logs/](packages/voice-logs/) | Developer voice log sink | TypeScript, Worker |

## Android 10 support

The Android app lowers its minimum version from Android 13 (API 33) to Android 10 (API 29) and keeps features working with a fallback where the system API is missing.

- `MIN_SDK` is `29` in `android/build-logic/src/main/kotlin/OpenCodePlugins.kt`; `targetSdk` stays `37`.
- API 30/31/33 calls in `android/` are guarded with `SDK_INT` checks and fallbacks (shaders, haptics, locale, predictive back, insets, search index, dictation, and others).
- `ModernAppLanguage.kt` uses reflection so R8 cannot inline API 33 types into code paths that run on older versions.
- `relay/` and `packages/` are unchanged.

Prebuilt APKs are available on the Releases page.

## Build

```sh
cd android
./gradlew :app:assembleRelease
```

Needs JDK 17 and the Android SDK with platform 37.

## License

MIT, see [LICENSE](LICENSE).
