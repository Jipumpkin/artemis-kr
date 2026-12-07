# Artemis KR (unofficial fork)

> **This is an unofficial, community-modified fork of [Artemis Android](https://github.com/ClassicOldSong/moonlight-android) by ClassicOldSong.**
> It is not affiliated with or endorsed by the Artemis, Apollo or Moonlight projects. Please report issues with these modifications here, not upstream.
>
> **Artemis Android의 비공식 수정판입니다.** 원작 프로젝트(Artemis / Apollo / Moonlight)와 무관하며, 이 수정판의 문제는 원작이 아닌 이 저장소에 알려 주세요.

## Changes in this fork / 변경 사항 (modified 2026-12-07)

- **Per-network presets (네트워크별 프리셋)**: Detects LAN / WAN / mobile data when connecting and lets you pick a settings profile (resolution, FPS, bitrate…) tagged for that network. Default preset per network, 5-second auto-select, resume keeps the previous preset.
  연결할 때 내부망/외부망/모바일 데이터를 감지하고, 해당 네트워크로 지정한 설정 프로필(해상도·FPS·비트레이트 등)을 골라 연결합니다.
- **Home Wi-Fi detection (집 Wi-Fi 판별)**: Registered Wi-Fi networks count as LAN even with a VPN on (needs location permission to read the Wi-Fi name).
- **Latency-based recommendation (응답 시간 기반 추천)**: On WAN / mobile data, measures the round-trip time to the host and recommends the lowest-bitrate preset on slow connections.
- **In-stream preset switching (스트리밍 중 프리셋 변경)**: Game menu → "Change network preset"; suggests a lower preset when the connection stays poor.
- **Mobile data usage warning (데이터 사용량 경고)**: Warns past a configurable amount and shows the data used per stream.
- **Profiles store only changed options (프로필 변경값만 저장)**: Profiles no longer snapshot every setting, so changes to the main settings still apply.
- **Korean translation (한국어 번역)**: Translated the remaining untranslated settings and messages.
- **`kr` build type**: Builds as "Artemis KR" (`com.limelight.noirkr`), installable side by side with the official app.

### Building / 빌드

```
gradlew assembleNonRoot_gameKr
```

To sign the `kr` build with your own key, create a git-ignored `keystore.properties` in the project root (`storeFile`, `storePassword`, `keyAlias`, `keyPassword`). Never commit your keystore or its passwords.
직접 서명하려면 프로젝트 루트에 `keystore.properties`를 만드세요 (git에서 제외됨). 서명 키와 비밀번호는 절대 커밋하지 마세요.

### License / 라이선스

Like the original project, this fork is licensed under the **GNU General Public License v3.0** (see [LICENSE](LICENSE)). All credit for the original work goes to ClassicOldSong, the Moonlight project and their contributors.
원작과 동일하게 GPL-3.0 라이선스를 따릅니다. 원작의 저작권은 원작자와 기여자들에게 있습니다.

---

# Artemis Android

Previously named Moonlight Noir

An open source client for [Apollo](https://github.com/ClassicOldSong/Apollo)/[Sunshine](https://github.com/LizardByte/Sunshine).

Artemis Android will allow you to stream your collection of games from your Windows PC to your Android device,
whether in your own home or over the internet.

Artemis is currently the best fork of Moonlight with loads of optimizations for office usage.

A more seamless experience with virtual display will be Artemis paired with [Apollo](https://github.com/ClassicOldSong/Apollo).

# Features

If you switch back to the main stream version, you'll be missing the following awesome features which are very unlikely to be added there:

1. Custom virtual buttons with import and export support.
2. [Custom resolutions](https://github.com/moonlight-stream/moonlight-android/pull/1349).
3. Custom bitrates.
4. [Multiple mouse mode switching](https://github.com/moonlight-stream/moonlight-android/pull/1304) (normal mouse, [multi-touch](https://github.com/moonlight-stream/moonlight-android/pull/1364), touchpad, disabled, local cursor mode).
5. Optimized virtual gamepad skins and free joystick.
6. External monitor mode.
7. Joycon D-pad support.
8. Simplified performance information display.
9. [Game back menu](https://github.com/moonlight-stream/moonlight-android/pull/1171).
10. Custom shortcut commands.
11. Easy soft keyboard switching.
12. Portrait mode.
13. Display on top mode, useful for foldable phones.
14. [Virtual touchpad space and sensitivity adjustment](https://github.com/moonlight-stream/moonlight-android/issues/1348#issuecomment-2236344729) for playing right-click view games, such as Warcraft.
15. Force use device's own vibration motor (in case your gamepad's vibration is not effective).
16. Gamepad debugging page to view gamepad vibration and gyroscope information, as well as Android kernel version information.
17. Trackpad tap/scrolling support
18. Natural track pad mode with touch screen
19. Non-QWERTY keyboard layout support
20. Quick Meta key with physical BACK button
21. Frame rate lock fix for some devices
22. Video scale mode: Fit/Fill/Stretch
23. View pan/zoom support
24. Rotate screen in-game
25. Add option to quit app directly
26. Samsung DeX scrolling support
27. Proper click/scroll/right-click for trackpad on generic Android tablet when using local cursor
28. Virtual Display integration with [Apollo](https://github.com/ClassicOldSong/Apollo)
29. Server Command integration with [Apollo](https://github.com/ClassicOldSong/Apollo)
30. Clipboard sync (requires Apollo)
31. SBS 3D for external Displays (Using AI MiDaS v2 Lite)

# Disclaimer

This is the `go away` version of Moonlight Android.

I got kicked from Moonlight and Sunshine's Discord server literally for helping people out.

This is what I got for finding a bug, opened an issue, getting no response, troubleshoot myself, fixed the issue myself, shared it by PR to the main repo hoping my efforts can help someone else during the maintainance gap.

Yes, I'm going away. Fixes and improvements on this fork are not necessarily be merged to the main repo either. I have also started [a fork of Sunshine called Apollo](https://github.com/ClassicOldSong/Apollo) and will add useful features that will never get merged by the main repo shortly. [Apollo](https://github.com/ClassicOldSong/Apollo) and [Moonlight Noir](https://github.com/ClassicOldSong/moonlight-android) will no longer be compatible with OG Sunshine and OG Moonlight eventually, but they'll work even better with much more carefully designed features.

The main repo had stayed silent for 5 months, with nobody actually responding to issues, and people are getting totally no help besides the limited FAQ in their Discord server. I tried to answer issues and questions, solve problems within my ablilty but I got kicked out just for helping others.

**PRs for feature improvements are welcomed here unlike the main repo, your ideas are more likely to be appreciated and your efforts are actually being respected. We welcome people who can and willing to share their efforts, helping yourselves and other people in need.**

**Update**: They have contacted me and apologized for this incident, but the fact it **happened** still motivated me to start my own fork.

## Downloads
* [Download APK directly](https://github.com/ClassicOldSong/moonlight-android/releases)
* [Use Obtainium](https://apps.obtainium.imranr.dev/redirect?r=obtainium://app/%7B%22id%22%3A%22com.limelight.noir%22%2C%22url%22%3A%22https%3A%2F%2Fgithub.com%2FClassicOldSong%2Fmoonlight-android%22%2C%22author%22%3A%22ClassicOldSong%22%2C%22name%22%3A%22Artemis%22%2C%22additionalSettings%22%3A%22%7B%5C%22apkFilterRegEx%5C%22%3A%5C%22nonRoot%5C%22%2C%5C%22matchGroutToUse%5C%22%3A%5C%22%241%5C%22%2C%5C%22versionExtractionRegEx%5C%22%3A%5C%22v(.%2B)%5C%22%7D%22%7D) (recommended)

## Building
* Install Android Studio and the Android NDK
* Run ‘git submodule update --init --recursive’ from within moonlight-android/
* In moonlight-android/, create a file called ‘local.properties’. Add an ‘ndk.dir=’ property to the local.properties file and set it equal to your NDK directory.
* Build the APK using Android Studio or gradle

## Authors

* [Cameron Gutman](https://github.com/cgutman)  
* [Diego Waxemberg](https://github.com/dwaxemberg)  
* [Aaron Neyer](https://github.com/Aaronneyer)  
* [Andrew Hennessy](https://github.com/yetanothername)

Moonlight is the work of students at [Case Western](http://case.edu) and was
started as a project at [MHacks](http://mhacks.org).
