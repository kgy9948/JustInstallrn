# JustInstallrn 사용 설명서

처음 쓰시는 분을 위한 설명서입니다. 화면은 에뮬레이터(Android 17)에서 예시 앱으로 찍었습니다. [English](#justinstallrn-guide-english)

## 먼저 읽어 주세요

- 믿을 수 있는 곳에서 받은 파일만 설치하세요.
- 설치하기 전에 서명과 권한을 확인하세요. 서명은 누가 만든 앱인지, 권한은 그 앱이 무엇을 할 수 있는지 알려 줍니다.
- 무선 디버깅, Shizuku, 루트로 설치하면 Google 의 개발자 확인을 거치지 않습니다. 그만큼 걸러 주는 것이 줄어듭니다.
- '위험한 설정'에서 Play 프로텍트나 검증 서비스를 끄면 폰의 보호가 줄어듭니다. 악성 앱을 모르고 설치할 수 있고, 은행이나 회사 앱이 열리지 않을 수 있습니다.
- 바꿔서 설치한 앱은 원래 앱의 업데이트를 받을 수 없습니다. 앱의 약관에 어긋나는지도 확인하세요.
- 다른 사람의 폰에는 허락 없이 쓰지 마세요.
- 아직 에뮬레이터에서만 시험했습니다. 이 앱은 Google 과 관계가 없고, 보증 없이 제공됩니다.

## 1. 앱 설치 허용하기

앱을 처음 열면 앱 설치를 허용하라는 안내가 나옵니다. '허용하러 가기'를 누르고 스위치를 켠 뒤 돌아오세요. Android 는 앱을 설치하는 앱마다 이렇게 한 번 허락을 받습니다.

## 2. 앱 설치하기

<img src="docs/img/shot-preview-ko.png" width="240" align="right" alt="설치하기 전에 보는 화면">

1. '파일 고르기'를 눌러 앱 파일을 고릅니다. 파일 앱에서 JustInstallrn 으로 공유해도 됩니다.
2. 누가 서명했는지, 어떤 권한을 쓰는지 확인합니다. 설치가 막힐 까닭이 있으면 맨 위에 먼저 알려 드립니다.
3. '설치'를 누릅니다. Android 의 창이 뜨면 거기서도 '설치'를 누릅니다. 처음 보는 앱이면 Play 프로텍트가 검사할지 물을 수 있으니, 그 창에도 답해 주세요.

이 앱으로 설치한 앱은 Android 12 부터 묻지 않고 업데이트되기도 합니다.

<br clear="right">

## 3. 무선 디버깅 맞추기

컴퓨터 없이 이 폰만으로, 묻지 않고 설치하는 방법입니다. Android 11 이상과 Wi-Fi 가 필요하고 한 번만 하면 됩니다.

1. 폰 설정의 휴대전화 정보에서 '빌드 번호'를 일곱 번 눌러 개발자 옵션을 켭니다. 삼성 폰에서는 휴대전화 정보 안의 '소프트웨어 정보'에 있습니다.
2. JustInstallrn 의 설정에서 '코드로 짝짓기'를 누릅니다. 폰의 개발자 옵션이 열립니다.
3. '무선 디버깅'을 켜고 들어가 '페어링 코드로 기기 페어링'을 누릅니다.
4. 화면에 나온 여섯 자리 숫자를, 그 창을 닫지 말고 JustInstallrn 의 알림에 적습니다.

'설치할 때만 켜기'를 고르면 설치하는 동안에만 무선 디버깅을 켰다가 원래대로 되돌립니다.

## 4. Shizuku 와 루트

이미 쓰고 계시다면 JustInstallrn 의 설정에서 허용만 하면 됩니다. 두 가지 모두 아직 실제로 시험하지는 못했습니다.

## 5. 개발자 확인에 막혔을 때

<img src="docs/img/shot-blocked-ko.png" width="240" align="right" alt="개발자 확인에 막힌 앱 아래에 나온 단추">

Android 가 개발자 확인을 이유로 설치를 막으면, 막힌 앱 아래에 다른 방법으로 설치하는 단추가 나옵니다. 누르면 개발자 확인을 거치지 않고 설치되니, 서명과 권한을 보고 믿을 수 있을 때만 누르세요. 준비된 방법이 없으면 준비하는 법을 보여 드립니다.

묻지 않고 다른 방법으로 넘어가는 일은 없습니다. Android 의 창에서 취소하신 앱은 설치되지 않습니다.

인터넷이 없어서 확인하지 못했다고 나오면, 연결한 뒤 다시 설치해 보세요.

<br clear="right">

## 6. Android 의 고급 절차

한 번 거쳐 두면 확인되지 않은 개발자의 앱도 설치할 수 있습니다.

1. 개발자 옵션을 켭니다.
2. 개발자 옵션에서 'Apps from unverified developers' 화면을 엽니다. JustInstallrn 의 '개발자 확인' 화면에서 바로 열 수도 있습니다.
3. 누가 시켜서 하는 일이 아닌지 답하고 폰을 다시 시작합니다.
4. 하루를 기다린 뒤 지문이나 PIN 으로 확인합니다. 7일 동안만 켤지, 계속 켜 둘지 고를 수 있습니다.

그 뒤에도 확인되지 않은 앱을 설치할 때에는 Android 가 한 번 더 경고합니다. 이 화면이 아직 없는 폰도 있습니다. [Google 의 설명](https://developer.android.com/developer-verification/guides/faq)을 2026년 12월 27일에 확인했습니다.

## 7. 컴퓨터로 설치하기

Wi-Fi 가 없거나 Android 10 이하라면 컴퓨터에서 이 명령으로 설치할 수 있습니다.

```
adb install --user 0 "app.apk"
```

## 8. 삼성 폰에서 자꾸 막히면

'보안 위험 자동 차단'이 켜져 있으면 스토어 밖에서 받은 앱과 디버깅이 막힐 수 있습니다. 설정의 '보안 및 개인정보 보호'에서 확인해 보세요. 끄면 보호가 줄어드니 직접 판단해 주세요. JustInstallrn 은 이 설정을 바꾸지 않습니다.

## 9. 옛 버전으로 되돌리기

앱을 업데이트할 때 옛 버전을 보관함에 넣어 둡니다. 새 버전이 마음에 들지 않으면 보관함에서 옛 버전을 골라 되돌리세요. 파일로 내보내 다른 기기로 옮길 수도 있습니다.

보관함의 '규칙이 바뀌기 전에'에서는 스토어 밖에서 받은 앱을 모두 한꺼번에 보관합니다. 만들어진 설치 세트를 열면 앱마다 서명과 권한을 보여 주고, 고른 것만 차례로 설치합니다.

### 새 폰으로 옮기기

1. 옛 폰의 '보관함'에서 옮길 앱을 보관해 둡니다. '직접 설치한 앱 모두 보관'을 쓰면 한 번에 됩니다.
2. '꾸러미 만들기'를 눌러 담을 앱을 고르고 저장할 곳을 정합니다.
3. 만든 파일을 새 폰으로 옮기고, 새 폰의 JustInstallrn 에서 '꾸러미 열기'로 고릅니다.
4. 만들어진 설치 세트를 열어 서명과 권한을 보고 설치합니다.

앱의 데이터와 로그인은 옮겨지지 않습니다. '바꿔서 설치'한 앱을 이어서 바꾸려면 설정에서 내 서명 열쇠도 따로 내보내세요.

## 10. 위험한 설정과 되돌리는 법

'개발자 확인' 화면에서 Play 프로텍트의 설치 검사와 검증 서비스를 끌 수 있습니다. 권하지 않습니다. 세 번 경고를 읽고 문장을 직접 입력해야 하며, 붙여 넣기는 되지 않습니다.

꺼 둔 동안에는 첫 화면에 띠가 보입니다. 띠를 누르고 '모두 되돌리기'를 누르면 원래대로 돌아갑니다. 정한 시간 뒤에 저절로 되돌리게 할 수도 있습니다.

검증 서비스는 끌 때도 켤 때도 무선 디버깅, Shizuku, 루트 가운데 하나가 필요합니다. 앱에서 되돌릴 수 없으면 컴퓨터에서 이 명령을 쓰세요. 이름은 폰마다 다를 수 있으니, 앱의 'PC 명령 보기'에 나오는 것이 정확합니다.

```
adb shell settings put global package_verifier_user_consent 1
adb shell pm enable --user 0 com.google.android.verifier
```

## 11. 자주 나오는 문제

- **서명이 다르다고 합니다.** 깔려 있는 앱과 다른 사람이 서명한 파일입니다. 옛 앱을 지워야 설치할 수 있고, 그 앱의 데이터도 지워집니다. 파일의 출처를 다시 확인해 보세요.
- **조각이 모자란다고 합니다.** 여러 조각으로 나뉜 앱입니다. 받은 묶음 파일(APKS, XAPK, APKM)을 풀지 말고 그대로 여세요.
- **더 새 버전이 깔려 있다고 합니다.** 대부분의 폰은 데이터를 둔 채 옛 버전으로 바꾸지 못합니다. 앱을 지우고 설치하는 단추가 나오지만, 데이터도 함께 지워집니다.

## 12. JustInstallrn 지우기

위험한 설정을 꺼 두셨다면 먼저 '모두 되돌리기'를 누르세요. 그런 다음 폰 설정에서 앱을 지우면 됩니다. 보관함에 넣어 둔 파일도 함께 지워지니, 필요한 것은 미리 내보내세요.

## FreeDroidWarn

이 앱이 켜질 때 보여 주는 안내는 woheller69 님이 만든 오픈소스 라이브러리에서 가져왔습니다. 앱을 만드신다면 여러분의 앱에도 넣어 주시고, 그렇지 않더라도 별을 눌러 널리 알려 주세요: <https://github.com/woheller69/FreeDroidWarn>

---

# JustInstallrn Guide (English)

For first-time users. Pictures were taken on an emulator (Android 17) with an example app.

## Please read this first

- Only install files from places you trust.
- Check the signer and permissions before installing. The signer tells you who made the app, the permissions what it can do.
- Installs with wireless debugging, Shizuku or root skip Google's developer verification. Less is filtered out for you.
- Turning off Play Protect or the verifier under "Risky settings" weakens the phone's protection. You could install malware without noticing, and banking or company apps may refuse to open.
- An app you changed no longer gets the original's updates. Check whether its terms allow changing it.
- Never use it on someone else's phone without their permission.
- So far it has only been tested on an emulator. This app has nothing to do with Google and comes without warranty.

## 1. Allow installs

At the first start the app asks you to allow installing apps. Tap "Open the setting", turn the switch on and come back. Android asks this once for every app that installs others.

## 2. Install an app

<img src="docs/img/shot-preview-en.png" width="240" align="right" alt="What you see before installing">

1. Tap "Pick files" and choose an app file, or share it to JustInstallrn from your file manager.
2. Check who signed it and which permissions it uses. If something would block the install, it is shown at the top.
3. Tap "Install", and "Install" again in Android's own window. For an app it hasn't seen, Play Protect may ask about a scan; answer that window too.

From Android 12 on, apps installed with this app can sometimes be updated without asking.

<br clear="right">

## 3. Set up wireless debugging

Installs without asking, on the phone alone, without a computer. Needs Android 11 or newer and Wi-Fi. You do this once.

1. In the phone's settings, open About phone and tap "Build number" seven times to turn on Developer options. On Samsung phones it is under "Software information" there.
2. In JustInstallrn's Settings tap "Pair with a code". The phone's Developer options open.
3. Turn on "Wireless debugging", open it and tap "Pair device with pairing code".
4. Leave that window open and type its six digits into JustInstallrn's notification.

With "Only while installing", wireless debugging comes on for an install and goes back afterwards.

## 4. Shizuku and root

If you already use one, just allow it in JustInstallrn's Settings. Neither has been tested for real yet.

## 5. When developer verification blocks an app

<img src="docs/img/shot-blocked-en.png" width="240" align="right" alt="The button under a blocked app">

If Android refuses an install because of developer verification, buttons for the other ways appear under the blocked app. They skip the verification, so only tap one if you checked the signer and permissions and trust the app. If no way is ready, you see how to set one up.

The app never switches over without asking. An app you cancel in an Android window is not installed.

If it says that the internet couldn't be reached, connect and install again.

<br clear="right">

## 6. Android's advanced flow

Done once, it lets you install apps from unverified developers.

1. Turn on Developer options.
2. In Developer options open "Apps from unverified developers", or open it from JustInstallrn's "Android developer verification" screen.
3. Confirm that nobody is talking you into it, and restart the phone.
4. Wait a day, then confirm with fingerprint or PIN. Choose 7 days or for good.

Android still warns you before each unverified app. Not every phone has this screen yet. Checked against [Google's FAQ](https://developer.android.com/developer-verification/guides/faq) on 27 December 2026.

## 7. Install from a computer

Without Wi-Fi, or on Android 10 and older, use this command on a computer.

```
adb install --user 0 "app.apk"
```

## 8. If it keeps failing on a Samsung phone

Auto Blocker can stop apps from outside a store and debugging. Look for it in Settings under "Security and privacy". Turning it off reduces protection, so that choice is yours. JustInstallrn does not change it.

## 9. Go back to an old version

Updating an app puts its old version in the vault. If you don't like the new one, pick the old one there. You can also export it to a file for another device.

"Before the rules change" in the vault keeps every app you got outside a store. Open the set it makes to see each app's signer and permissions, then install the ones you pick.

### Move to a new phone

1. On the old phone, keep the apps you want in the vault. 'Keep all sideloaded apps' does it in one go.
2. Tap 'Make a bundle', pick the apps and choose where to save it.
3. Copy the file to the new phone and pick it there with 'Open a bundle'.
4. Open the install set that was made, check signers and permissions, and install.

App data and sign-ins don't move. To keep changing apps you changed before, export your signing key in Settings as well.

## 10. Risky settings and how to undo them

On the "Android developer verification" screen you can turn off Play Protect's install scan and the verifier. This is not recommended. It takes three warnings and a sentence you type yourself; pasting doesn't work.

While something is off, a banner stays on the first screen. Tap it and then "Put it all back". You can also have it go back by itself after a set time.

The verifier needs wireless debugging, Shizuku or root both to go off and to come back. If the app can't do it, use these commands on a computer. Names can differ, so prefer the ones under "Show the PC command" in the app.

```
adb shell settings put global package_verifier_user_consent 1
adb shell pm enable --user 0 com.google.android.verifier
```

## 11. Common problems

- **It says the signature differs.** Someone other than the installed app's maker signed the file. You would have to remove the old app and lose its data. Check again where the file came from.
- **It says parts are missing.** The app is split into parts. Open the bundle you downloaded (APKS, XAPK, APKM) as it is, without unpacking it.
- **It says a newer version is installed.** Most phones can't go back while keeping the data. A button removes the app first, but its data goes too.

## 12. Remove JustInstallrn

If you turned off a risky setting, tap "Put it all back" first. Then uninstall the app in the phone's settings. Files in the vault are removed with it, so export what you need.

## FreeDroidWarn

The notice at the start comes from an open-source library by woheller69. If you make apps, please add it to yours. If you don't, a star and a share help a lot: <https://github.com/woheller69/FreeDroidWarn>
