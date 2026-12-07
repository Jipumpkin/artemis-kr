# Artemis KR

> **비공식 수정판 안내**
> 본 저장소는 ClassicOldSong의 [Artemis Android](https://github.com/ClassicOldSong/moonlight-android)를 수정한 비공식 배포판이다.
> Artemis, Apollo, Moonlight 원작 프로젝트와는 관계가 없으며, 원작자의 승인이나 보증을 받지 않았다.
> 본 수정판에서 발생한 문제는 원작 저장소가 아닌 본 저장소의 [Issues](https://github.com/Jipumpkin/artemis-kr/issues)에 등록한다.

Artemis KR은 [Apollo](https://github.com/ClassicOldSong/Apollo) / [Sunshine](https://github.com/LizardByte/Sunshine) 호스트에 접속하는 안드로이드 원격 스트리밍 클라이언트이다.
원작 Artemis의 기능을 그대로 유지하면서, 국내 사용 환경(집 내부망, 외부 Wi-Fi, 모바일 데이터 요금제)에 맞춘 네트워크별 화질 프리셋 기능과 한국어 번역을 추가하였다.

## 주요 변경 사항

| 기능 | 내용 |
|---|---|
| 네트워크별 프리셋 | 접속 시 내부망 / 외부망 / 모바일 데이터를 자동 판별하고, 해당 네트워크에 지정된 설정 프로필(해상도·FPS·비트레이트 등)로 연결한다. |
| 연결 전 프리셋 선택 | 프리셋이 여러 개인 경우 선택창을 표시한다. 5초간 입력이 없으면 기본 프리셋으로 연결한다. |
| 응답 시간 기반 추천 | 외부망·모바일 데이터에서 호스트까지의 응답 시간을 측정하여, 80ms를 초과하면 가장 낮은 비트레이트의 프리셋을 추천한다. |
| 집 Wi-Fi 판별 | 등록한 Wi-Fi에 연결된 경우 VPN(Tailscale 등) 사용 여부와 관계없이 내부망으로 판별한다. |
| 스트리밍 중 프리셋 변경 | 게임 메뉴에서 다른 프리셋으로 재연결할 수 있다. 연결 불량이 10초 이상 지속되면 낮은 프리셋으로의 전환을 제안한다. |
| 모바일 데이터 사용량 경고 | 설정한 사용량(500MB~5GB)을 초과하면 경고하고, 스트리밍 종료 시 사용량을 표시한다. |
| 프로필 저장 방식 개선 | 프로필에는 기본 설정과 다른 항목만 저장한다. 프로필에서 변경하지 않은 항목은 기본 설정의 변경 사항을 따른다. |
| 한국어 번역 | 원작에서 번역되지 않았던 설정 항목과 안내 문구를 한국어로 번역하였다. |
| 별도 앱으로 설치 | 앱 이름 `Artemis KR`, 패키지명 `com.limelight.noirkr`로 빌드되어 공식 Artemis와 함께 설치할 수 있다. |

## 요구 사항

- 안드로이드 5.0 이상
- 호스트: Apollo 권장 (Sunshine도 사용 가능)
- 대부분의 스마트폰은 `arm64-v8a` APK를 사용한다.

## 설치

1. [Releases](https://github.com/Jipumpkin/artemis-kr/releases) 페이지에서 APK를 내려받는다.
2. 기기에서 "출처를 알 수 없는 앱 설치"를 허용한 뒤 설치한다.
3. 공식 Artemis와는 별개의 앱이므로, 최초 실행 시 호스트와 다시 페어링해야 한다.

> 공식 Artemis와 Artemis KR이 모두 `art://` 링크를 처리하므로, 해당 링크 실행 시 앱 선택창이 표시될 수 있다.

## 사용 방법

### 1. 기능 활성화

설정 → **네트워크별 프리셋**을 켠다. 하위 항목은 다음과 같다.

| 항목 | 설명 |
|---|---|
| 연결할 때 프리셋 선택 | 프리셋이 여러 개일 때 선택창을 표시한다. 끄면 기본 프리셋으로 즉시 연결한다. |
| 집 Wi-Fi 이름 | 내부망으로 간주할 Wi-Fi 이름. 여러 개는 쉼표로 구분한다. |
| 현재 Wi-Fi를 집 Wi-Fi로 등록 | 현재 연결된 Wi-Fi 이름을 등록한다. 위치 권한과 위치 서비스가 필요하다. |
| 모바일 데이터 사용량 경고 | 경고 기준 사용량을 지정한다. 기본값은 1GB이다. |

### 2. 프리셋(프로필) 작성

프로필 관리에서 프로필을 만들고, 프로필별로 해상도·FPS·비트레이트를 지정한다.
이후 프로필 편집 화면의 메뉴(⋮) → **네트워크 지정**에서 사용할 네트워크와 기본 프리셋 여부를 선택하고 저장한다.

구성 예시는 다음과 같다.

| 프로필 | 해상도 / FPS / 비트레이트 | 네트워크 지정 |
|---|---|---|
| 집-고화질 | 1440p / 120 / 80Mbps | 내부망 (기본) |
| 집-중간 | 1440p / 60 / 40Mbps | 내부망 |
| 집-저화질 | 720p / 30 / 10Mbps | 내부망 |
| 외부-양호 | 720p / 120 / 20Mbps | 외부망 (기본), 모바일 데이터 |
| 외부-불량 | 720p / 30 / 8Mbps | 외부망, 모바일 데이터 |
| 데이터-절약 | 480p / 30 / 3Mbps | 모바일 데이터 (기본) |

하나의 프로필에 여러 네트워크를 지정할 수 있다. 위 예시에서 모바일 데이터 환경은 외부망 프리셋 두 개와 데이터 절약 프리셋을 함께 사용한다.

### 3. 네트워크 판별 기준

접속 시 다음 순서로 판별한다.

1. 모바일 데이터 또는 데이터 요금제 네트워크인 경우 → **모바일 데이터**
2. 등록된 집 Wi-Fi에 연결된 경우 → **내부망**
3. VPN이 활성화된 경우 → **외부망**
4. 호스트 주소가 같은 네트워크 대역이거나 사설 IP인 경우 → **내부망**
5. 그 외 → **외부망**

해당 네트워크에 지정된 프리셋이 없으면 기존 설정으로 연결한다.

## 주의 사항

- **실행 중인 앱에 재접속하는 경우**: 같은 네트워크에서는 직전에 사용한 프리셋을 그대로 적용한다. 해상도가 다른 프리셋으로 재접속하면 호스트의 가상 디스플레이가 의도대로 변경되지 않을 수 있다.
- **스트리밍 중 프리셋 변경**: 호스트의 앱을 종료하지 않고 재접속하므로 위와 같은 제한이 적용된다.
- **응답 시간 측정**은 연결 전 TCP 접속 시간을 이용한 간이 측정으로, 실제 대역폭과는 차이가 있을 수 있다.
- **데이터 사용량**은 안드로이드 시스템 통계를 기준으로 하며, 통신사 집계와 차이가 있을 수 있다.

## 빌드

JDK 17과 Android SDK(NDK 27.0.12077973 포함)가 필요하다.

```
git clone --recursive https://github.com/Jipumpkin/artemis-kr.git
cd artemis-kr
gradlew assembleNonRoot_gameKr
```

빌드 결과물은 `app/build/outputs/apk/nonRoot_game/kr/`에 생성된다.

직접 서명하려면 프로젝트 루트에 `keystore.properties` 파일을 만들고 다음 항목을 기재한다. 이 파일은 git에서 제외되어 있다.

```
storeFile=서명 키 파일 경로
storePassword=키 저장소 비밀번호
keyAlias=키 별칭
keyPassword=키 비밀번호
```

> 서명 키 파일(`.jks`)과 비밀번호는 절대 저장소에 커밋하지 않는다.

## 라이선스

본 수정판은 원작과 동일하게 **GNU General Public License v3.0**을 따른다. 전문은 [LICENSE](LICENSE)를 참조한다.

- 원작: [Artemis Android](https://github.com/ClassicOldSong/moonlight-android) © ClassicOldSong 및 기여자
- 기반 프로젝트: [Moonlight Android](https://github.com/moonlight-stream/moonlight-android) © Moonlight 프로젝트 및 기여자
- 수정: 2026-12-07, 위 "주요 변경 사항"에 기재된 기능 추가 및 한국어 번역

원작 저작권은 원작자와 기여자에게 있으며, 본 수정판의 배포 및 재배포 역시 GPL-3.0 조건을 따라야 한다.

---

<details>
<summary>원작 README (영문)</summary>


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

</details>
