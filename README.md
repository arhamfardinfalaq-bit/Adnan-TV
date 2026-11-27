# Adnan Tv (Android source project)

A starter Android IPTV app that loads a user-provided M3U/M3U8 playlist URL, parses `#EXTINF` channel metadata, groups channels by `group-title`, searches channels, and plays selected streams using AndroidX Media3/ExoPlayer.

## Build
1. Install Android Studio (with Android SDK 35) and JDK 17.
2. Open this folder (`AdnanTv`) in Android Studio.
3. Allow Gradle sync, then Build > Build Bundle(s) / APK(s) > Build APK(s).

Output APK: `app/build/outputs/apk/debug/app-debug.apk`.

## Notes
- Only use M3U playlists and streams you own or are authorized to access.
- This is an initial functional M3U player, not a byte-for-byte copy of Bongo Live TV. Bongo account, payment, cloud sync, and proprietary server functions are not included. The supplied Bongo APK was inspected at package-content level; its full screens and backend cannot be reproduced from the APK alone.
- Some providers require headers, tokens, cookies, or special Xtream Codes login support. This first version supports direct M3U URLs and common HLS/HTTP stream URLs.
