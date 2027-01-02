<p align="center"><img src="branding/JustInstallrn_192.png" width="96" alt=""></p>

# JustInstallrn

Android 앱 파일을 설치하기 전에 안을 들여다보고, 필요하면 고치고, 마음에 들지 않으면 옛 버전으로 돌아가는 앱입니다. Google 의 개발자 확인에 막힌 앱도 이어서 설치할 수 있습니다.

[앱 페이지](https://kgy9948.github.io/JustInstallrn/) | [사용 설명서](GUIDE.md) | [APK 받기](https://github.com/kgy9948/JustInstallrn/releases/latest) | [English](#justinstallrn-english)

> **먼저 읽어 주세요**
> - 믿을 수 있는 곳에서 받은 파일만 설치하세요. 설치하기 전에 **누가 서명했는지, 어떤 권한을 쓰는지** 꼭 확인하세요.
> - 무선 디버깅, Shizuku, 루트로 설치하면 Google 의 개발자 확인을 거치지 않습니다. 그만큼 걸러 주는 것이 줄어듭니다.
> - '위험한 설정'에서 Play 프로텍트나 검증 서비스를 끄면 폰의 보호가 줄어들고, 은행이나 회사 앱이 열리지 않을 수 있습니다.
> - 바꿔서 설치한 앱은 원래 앱의 업데이트를 받을 수 없습니다.
> - 다른 사람의 폰에는 허락 없이 쓰지 마세요.
> - 아직 에뮬레이터에서만 시험했습니다. 이 앱은 Google 과 관계가 없고, 보증 없이 제공됩니다.

## FreeDroidWarn

**<https://github.com/woheller69/FreeDroidWarn>**

앱이 켜질 때 개발자 확인 제도를 알려 주는 오픈소스 라이브러리입니다. woheller69 님이 만들었고, 이 앱이 보여 주는 안내문도 여기서 가져왔습니다.

- 앱을 만드신다면 여러분의 앱에도 넣어 주세요.
- 그렇지 않더라도 별을 누르고 주변에 알려 주시면 큰 힘이 됩니다.

FreeDroidWarn 을 만든 분이 이 앱을 보증하거나 추천한 것은 아닙니다.

## 할 수 있는 일

- **열기**: APK, 여러 조각으로 나뉜 앱, APKS와 XAPK와 APKM 묶음, OBB 자료를 엽니다. 파일 고르기, 공유, 폴더 훑기, https 주소로 열 수 있습니다.
- **설치 전 확인**: 권한을 쉬운 말로 보여 주고, 서명과 버전, 깔린 앱과 다른 점, 설치가 막힐 까닭을 알려 줍니다.
- **세 가지 설치 방법**: Android 의 설치 창, 이 폰의 무선 디버깅(컴퓨터가 필요 없음), Shizuku 나 루트.
- **막혔을 때**: 개발자 확인으로 막힌 앱에는 다른 방법으로 설치하는 단추가 나옵니다. 묻지 않고 넘어가는 일은 없습니다.
- **개발자 확인 화면**: 이 폰의 지금 상태, 제도가 시작된 날짜와 나라, Android 의 고급 절차, 컴퓨터로 설치하는 명령을 모아 두었습니다.
- **설치할 때만 디버깅**: 설치를 시작할 때 무선 디버깅을 켜고, 끝나면 원래대로 되돌립니다.
- **바꿔서 설치**: 이름, 아이콘, 버전을 바꾸고 필요 없는 권한을 뺀 뒤 내 서명으로 설치합니다.
- **믿어도 되는지**: 깔린 앱과 무엇이 달라지는지, 이름만 같은 다른 앱은 아닌지, 만든 사람이 알려 준 확인 값(SHA-256)과 맞는지 보여 줍니다.
- **보관함**: 옛 버전으로 되돌리고, 파일로 내보내고, 여러 앱을 묶어 한 번에 설치합니다. 묶음을 설치하기 전에도 앱마다 서명과 권한을 보여 줍니다.
- **새 폰으로 이사**: 보관함을 파일 하나로 만들어 새 폰에서 엽니다. 확인 값과 서명이 맞는 앱만 들어갑니다 (데이터와 로그인은 빼고).

Android 8 이상에서 됩니다. 폰의 기본 사용자에게만 설치하며, 업무 프로필이나 듀얼 앱, 보안 폴더에는 설치하지 않습니다.

### 위험한 설정

Play 프로텍트의 설치 검사와 시스템의 개발자 검증 서비스를 끄는 스위치입니다. 처음에는 손대지 않은 상태이고, 권하지 않습니다. 세 번 경고를 읽고 문장을 직접 입력해야 끌 수 있습니다. 끄기 전에 다시 켤 수 있는지 먼저 시험하고, 되지 않으면 끄지 않습니다. 정한 시간 뒤에 저절로 되돌리게 할 수도 있습니다. 모두 본인 책임입니다.

### 직접 만들기

`cd android && ./gradlew :app:assembleRelease` (JDK 17 이상, Android SDK 35)

---

# JustInstallrn (English)

Look inside an Android app file before you install it, change it if you like, and go back to the old version if you don't like the new one. You can carry on when Google's developer verification blocks an app.

[App page](https://kgy9948.github.io/JustInstallrn/?lang=en) | [Guide](GUIDE.md#justinstallrn-guide-english) | [Download](https://github.com/kgy9948/JustInstallrn/releases/latest)

> **Please read this first**
> - Only install files from places you trust. Before installing, always check **who signed the app and which permissions it uses**.
> - Installs with wireless debugging, Shizuku or root skip Google's developer verification. Less is filtered out for you.
> - Turning off Play Protect or the verifier under "Risky settings" weakens the phone's protection, and banking or company apps may refuse to open.
> - An app you changed no longer gets the original's updates.
> - Never use it on someone else's phone without their permission.
> - So far it has only been tested on an emulator. This app has nothing to do with Google and comes without warranty.

## FreeDroidWarn

**<https://github.com/woheller69/FreeDroidWarn>**

An open-source library by woheller69 that lets an app tell its users about developer verification. The notice in this app comes from it.

- If you make apps, please add it to yours.
- If you don't, a star and a share help a lot.

The author of FreeDroidWarn does not endorse or recommend this app.

## What it does

- **Open**: APKs, apps split into parts, APKS, XAPK and APKM bundles, OBB data; from the file picker, the share menu, a folder or an https address.
- **Check first**: permissions in plain words, signer, version, differences from the installed app, and why an install would fail.
- **Three ways to install**: Android's install window, this phone's own wireless debugging (no computer), Shizuku or root.
- **When blocked**: an app refused by developer verification gets a button for each other way. It never switches over without asking.
- **Developer verification screen**: this phone's state, dates and countries, Android's advanced flow, and the command for a PC.
- **Debugging only while installing**: wireless debugging comes on for an install and goes back afterwards.
- **Change first**: change name, icon or version, drop permissions, and install with your own signature.
- **Can you trust it**: shows what changes against the installed app, spots apps that only share a name, and compares the SHA-256 the maker published.
- **Vault**: go back to old versions, export files, and install several apps as a set. You see each app's signer and permissions before a set is installed.
- **Move to a new phone**: turns the vault into one file. Only apps whose checksum and signer match go in (without data and sign-ins).

Android 8 or newer. It only installs for the phone's main user, never into a work profile, dual-app space or secure folder.

### Risky settings

Switches for Play Protect's install scan and the system's developer verifier. The app leaves both alone by default and does not recommend turning them off. That takes three warnings and a sentence you type yourself. Before switching off, the app tests that it can switch back on, and otherwise changes nothing. It can also put them back after a set time. You do this at your own risk.

### Build

`cd android && ./gradlew :app:assembleRelease` (JDK 17 or newer, Android SDK 35)

MIT License. Uses [ARSCLib](https://github.com/REAndroid/ARSCLib), apksig, the [Shizuku API](https://github.com/RikkaApps/Shizuku-API), AndroidX, and the text and links of [FreeDroidWarn](https://github.com/woheller69/FreeDroidWarn). See [NOTICE.md](NOTICE.md).
