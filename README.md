<p align="center"><img src="branding/JustInstallrn_192.png" width="96" alt=""></p>

# JustInstallrn

Android 앱을 원하는 대로 설치하는 앱입니다. 설치하기 전에 속을 들여다보고, 필요하면 바꾸고, 잘못되면 옛 버전으로 돌아갑니다. Google 의 '개발자 확인(developer verification)'으로 설치가 막혀도, Android 가 허락하는 길로 이어서 설치할 수 있습니다.

> **주의:** 이 버전(0.10.1)에서는 '위험한 설정'의 '시스템 개발자 검증 서비스 끄기'를 켜지 마세요. 끄면 앱에서 다시 켤 수 없습니다. 이미 끄셨다면 PC 에서 `adb shell pm enable --user 0 com.google.android.verifier` 로 되돌릴 수 있습니다. 다음 버전에서 고칩니다.
>
> **꼭 읽어 주세요.** 믿을 수 있는 곳에서 받은 파일만 설치하세요. 설치 전 미리 보기에서 **서명과 권한**을 꼭 확인하세요. 무선 디버깅·Shizuku·루트, 고급 절차, 그리고 '위험한 설정'은 **검사를 건너뜁니다** — 보호가 줄어듭니다. 바꿔서 설치한 앱은 서명이 달라져 원래 앱 위에 덮어쓸 수 없고 이어서 업데이트할 수 없습니다. 중요한 앱은 미리 백업하세요. 다른 사람의 폰에는 동의 없이 쓰지 마세요. 보증은 없습니다(MIT). 이 앱은 **Google 이 만들거나 보증한 것이 아닙니다.**

**세 단계로 시작:** ① 설치 › '앱 설치 허용'을 한 번 켜기 → ② 앱 파일(APK 등) 고르기 → ③ 미리 보기를 확인하고 설치. 자세한 길잡이는 [GUIDE.md](GUIDE.md) 를 보세요.

## FreeDroidWarn

이 앱이 보여 주는 'Android 개발자 확인' 안내는 **[FreeDroidWarn](https://github.com/woheller69/FreeDroidWarn)** 에서 가져왔습니다. woheller69 님이 만든 작은 오픈소스 라이브러리(Apache-2.0)로, 앱이 이용자에게 이 제도를 알려 줄 수 있게 해 줍니다.

- **앱 개발자라면**: 여러분의 앱에도 넣어 주세요.
- **그 밖의 분은**: 별(★)을 눌러 널리 알려 주세요.

[![FreeDroidWarn](https://img.shields.io/badge/FreeDroidWarn-★%20star%20%26%20share-blue)](https://github.com/woheller69/FreeDroidWarn) · <https://github.com/woheller69/FreeDroidWarn>

## 기능

- **열기**: APK, 나뉜 APK 여러 개, `.apks` · `.xapk` · `.apkm`, OBB. 파일 고르기 · 공유 · 폴더 훑기 · https 주소
- **미리 보기**: 권한(쉬운 말로) · 서명 · 버전 · 지원 Android · 프로세서, 깔린 앱과 다른 점, 설치가 막힐 이유
- **설치하는 세 가지 길**: 디버깅 없는 일반 설치 / 이 폰의 무선 디버깅(컴퓨터 필요 없음) / Shizuku · 루트
- **Android 개발자 확인 페이지**: 이 폰의 지금 상태, 날짜와 출처가 있는 연표, 막혀도 설치하는 법(고급 절차 · PC 명령), 제도에 대한 의견
- **설치할 때만 디버깅**: 한 번 짝지으면 설치를 시작할 때 무선 디버깅을 켜고 끝나면 켜기 전 상태로 되돌리기 (Android 11 이상, Wi-Fi 필요)
- **바꿔서 설치**: 조각 합치기, 이름 · 아이콘 · 패키지 · 버전 · Android 범위, 권한 · 부품 빼기 … 내 열쇠로 서명
- **보관함**: 업데이트 전에 옛 버전을 넣어 두고 되돌리기, 내보내기, 설치 세트
- 심플 · 플러스 · 클로드 에디션 테마, 태블릿 배치, 한국어 · English

Android 8.0 이상. 설치는 늘 폰의 기본 사용자에게만 합니다. 업무 프로필 · 듀얼 앱 · 보안 폴더에는 설치하지 않습니다.

> **위험한 설정(기본 꺼짐).** 설정보다 먼저 권하는 것은 위의 '검사받지 않는 길'입니다. 꼭 필요한 사람을 위해, Play 프로텍트 설치 검사와 시스템 개발자 검증 서비스를 끄는 스위치가 있습니다. 세 번 경고하고 문장을 직접 입력해야 켜지며, 켜 둔 것은 한 번에 되돌릴 수 있습니다. 끄면 보호가 사라지고, 은행·회사 앱이 안 될 수 있으며, 시스템 업데이트가 되돌릴 수 있습니다. **모두 본인 책임입니다.**

### 만들기
`cd android && ./gradlew :app:assembleRelease` (JDK 17 이상, Android SDK 35).

---

# JustInstallrn (English)

Installs Android apps your way: look inside first, change what you like, and go back to an old version when an update disappoints. When Google's **developer verification** blocks an install, you can continue over a way that Android allows.

> **Warning:** Do not use 'Turn off the system developer verifier' under 'Risky settings' in this version (0.10.1): the app cannot turn it back on. If you already did, undo it from a PC with `adb shell pm enable --user 0 com.google.android.verifier`. The next version fixes this.
>
> **Please read first.** Only install files from places you trust. Always check the **signer and permissions** in the preview. Wireless debugging, Shizuku, root, the advanced flow and the "Risky settings" **skip a check** — you get less protection. A changed app has a different signature: it can't overwrite the original or be updated later. Back up important apps first. Never use it on someone else's phone without their consent. No warranty (MIT). This app is **not made or endorsed by Google.**

**Start in three steps:** ① turn on "allow installing apps" once → ② pick an app file → ③ check the preview and install. See [GUIDE.md](GUIDE.md).

## FreeDroidWarn

The "Android developer verification" notice shown by this app comes from **[FreeDroidWarn](https://github.com/woheller69/FreeDroidWarn)**, a small open-source library by woheller69 (Apache-2.0) that lets an app tell its users about this policy.

- **App developers:** add it to your app.
- **Everyone else:** star (★) and share it.

<https://github.com/woheller69/FreeDroidWarn>

## Features

- **Open**: APK, split APKs, `.apks`, `.xapk`, `.apkm`, OBB; from the picker, share menu, a folder or an https link
- **Preview**: permissions in plain words, signer, versions, Android range, processor, differences from the installed app, reasons it would be refused
- **Three ways to install**: normal (no debugging) / this phone's own wireless debugging (no computer) / Shizuku or root
- **Developer verification page**: this phone's current state, a timeline with dates and source, how to install when blocked (advanced flow, PC command), and an opinion on the policy
- **Debugging only while installing**, **Change first**, **Vault** (keep old versions, export, install sets)
- Simple/Plus/Claude themes, tablet layout, Korean and English

Android 8.0+. Always installs for the phone's main user only.

> **Risky settings (off by default).** The recommended choice is the unchecked ways above. For those who really need it, there are switches to turn off Play Protect's install scan and the system developer verifier. They require three warnings and a typed sentence, and can be put back with one tap. Turning them off removes protection; banking/company apps may stop working and a system update can switch them back. **You do this at your own risk.**

MIT License. Uses [ARSCLib](https://github.com/REAndroid/ARSCLib), apksig, [Shizuku API](https://github.com/RikkaApps/Shizuku-API), AndroidX and the text/links of [FreeDroidWarn](https://github.com/woheller69/FreeDroidWarn); see [NOTICE.md](NOTICE.md).
