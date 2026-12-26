# JustInstallrn 사용 설명서

처음 쓰는 분을 위한 길잡이입니다. 아래 영어 설명은 한국어 다음에 있습니다. 그림은 에뮬레이터(Android 17)에서 지어낸 예시 앱으로 찍은 것입니다.

| 개발자 확인 페이지 | 위험한 설정 경고 | 설치 전 미리 보기 |
|---|---|---|
| ![개발자 확인 페이지](docs/img/shot-policy-ko.png) | ![위험한 설정](docs/img/shot-gate-en.png) | ![미리 보기](docs/img/shot-preview-ko.png) |

## 꼭 읽어 주세요
- 믿을 수 있는 곳에서 받은 파일만 설치하세요.
- 설치 전 **미리 보기**에서 서명과 권한을 꼭 확인하세요. 서명은 "누가 만들었는지"를, 권한은 "무엇을 할 수 있는지"를 말해 줍니다.
- 무선 디버깅 · Shizuku · 루트, 고급 절차, '위험한 설정'은 **검사를 건너뜁니다.** 보호가 줄어듭니다.
- Play 프로텍트나 검증 서비스를 끄면: 악성 앱이 걸러지지 않을 수 있고, 은행·회사 앱이 안 될 수 있으며, 시스템 업데이트가 되돌릴 수 있습니다. 끄기 전에 중요한 앱을 백업하세요. 되돌리는 법은 아래에 있습니다.
- 바꿔서 설치한 앱은 서명이 달라져 이어서 업데이트할 수 없고, 일부 앱의 약관에 어긋날 수 있습니다.
- 다른 사람의 폰에는 그 사람의 동의 없이 쓰지 마세요. 보증은 없습니다(MIT). 이 앱은 Google 이 만들거나 보증한 것이 아닙니다. 아직 실제 폰에서 두루 시험하지는 못했습니다.

## 1. 앱 설치 허용하기
설치 › '앱 설치 허용'을 한 번 켭니다. Android 는 앱을 설치하는 앱마다 한 번씩 허락을 받습니다.

## 2. 일반 설치
앱 파일을 고르면 미리 보기가 나옵니다. 서명·권한을 확인하고 '설치'를 누르면 Android 의 설치 창이 뜹니다. 전에 이 앱으로 설치한 앱의 업데이트는 Android 12 부터 묻지 않고 되기도 합니다.

## 3. 무선 디버깅 한 번 맞추기 (컴퓨터 없이)
Android 11 이상, Wi-Fi 가 필요합니다. 개발자 옵션(설정 › 휴대전화 정보 › 빌드 번호를 일곱 번 누름)을 켜고, **무선 디버깅**을 켭니다.
- 삼성: 설정 › 개발자 옵션 › 무선 디버깅.
- 픽셀: 설정 › 시스템 › 개발자 옵션 › 무선 디버깅.
앱의 설정 › 무선 디버깅에서 '코드로 짝짓기'를 누르고, 폰의 '페어링 코드로 기기 페어링' 창에 보이는 여섯 자리를 앱 알림에 적습니다.

## 4. Shizuku · 루트
Shizuku 를 쓰면 앱 설정에서 허용만 하면 됩니다. 루트 폰은 'su' 로 권한을 받습니다.

## 5. 개발자 확인으로 막힐 때
설치가 Google 의 개발자 확인으로 막히면, 위의 3·4 번 길로 이어서 설치하세요. 앱의 '설정 › 막히면 검사받지 않는 길로 알아서'를 켜 두면 자동으로 넘어갑니다.

## 6. 고급 절차 (advanced flow)
기기 설정에서 한 번만 거치면 확인받지 않은 앱도 설치됩니다: 개발자 옵션을 켜고, 하루를 기다린 뒤 지문·PIN 으로 확인하면 7일 또는 계속 켤 수 있습니다. 앱의 '개발자 확인' 페이지에 바로 가는 단추가 있습니다.

## 7. 컴퓨터로 설치하기
Wi-Fi 가 없거나 Android 10 이하면, PC 에서 `adb install --user 0 "app.apk"` 로 설치합니다.

## 8. 삼성 Auto Blocker (보안 위험 자동 차단)
삼성 폰의 '보안 위험 자동 차단'은 사이드로드 설치와 디버깅을 막을 수 있습니다. 설정 › 보안 및 개인 정보 보호 › 보안 위험 자동 차단에서 끌 수 있습니다. 이 앱은 그 설정을 바꾸지 않습니다.

## 9. 옛 버전 보관 · 되돌리기 · 내보내기
업데이트 전에 지금 버전을 보관함에 넣어 두면 나중에 되돌릴 수 있습니다. 보관함에서 내보내 다른 기기로 옮기거나, 규칙이 바뀌기 전에 미리 받아 두세요.

## 10. 위험한 설정과 되돌리기
'개발자 확인' 페이지 › 위험한 설정에서 Play 프로텍트 설치 검사와 검증 서비스를 끌 수 있습니다(세 번 경고 + 문장 입력). 꺼 둔 동안에는 메인 화면에 띠가 보이고, '모두 되돌리기'를 누르면 되돌아갑니다. 검증 서비스는 끌 때도 켤 때도 무선 디버깅, Shizuku, 루트 가운데 하나가 필요합니다. 앱에서 되돌릴 수 없으면 PC 에서 아래 명령을 쓰세요. 앱의 'PC 명령 보기'에 이 폰의 실제 이름이 든 명령이 나옵니다.
```
adb shell settings put global package_verifier_user_consent 1
adb shell pm enable --user 0 com.google.android.verifier
```

## 11. 자주 나오는 문제
- "앱 설치 허용 필요": 1번을 하세요.
- "서명이 다릅니다": 바꾼 앱이거나 다른 서명입니다. 옛 앱을 지워야 깔 수 있고 데이터가 지워집니다.
- "조각이 모자랍니다": 묶음(.apks · .xapk · .apkm)을 통째로 여세요.

## 12. 모두 되돌리고 앱 지우기
위험한 설정을 켰다면 먼저 '모두 되돌리기'를 누르세요. 그런 다음 폰 설정에서 JustInstallrn 을 지우면 됩니다.

## FreeDroidWarn
이 앱의 개발자 확인 안내는 woheller69 님의 오픈소스 라이브러리 **FreeDroidWarn**(Apache-2.0)에서 가져왔습니다. 앱 개발자라면 넣어 주시고, 그 밖의 분은 별을 눌러 알려 주세요: <https://github.com/woheller69/FreeDroidWarn>

---

# JustInstallrn Guide (English)

A guide for first-time users. Screenshots use made-up example apps on an emulator (Android 17).

| Developer verification page | Risky-settings warning | Preview before install |
|---|---|---|
| ![Developer verification page](docs/img/shot-policy-ko.png) | ![Risky settings](docs/img/shot-gate-en.png) | ![Preview](docs/img/shot-guide-en.png) |

## Please read first
- Only install files from places you trust.
- Always check the **signer and permissions** in the preview. The signer says who made it; the permissions say what it can do.
- Wireless debugging, Shizuku, root, the advanced flow and "Risky settings" **skip a check** — you get less protection.
- Turning off Play Protect or the verifier: malware may not be caught, banking/company apps may stop working, and a system update can switch it back. Back up important apps first; undo steps are below.
- A changed app has a different signature: it can't be updated later and may break an app's terms.
- Never use it on someone else's phone without their consent. No warranty (MIT). Not made or endorsed by Google. Not yet widely tested on real phones.

## 1. Allow installing apps
Install › turn on "allow installing apps" once.

## 2. Normal install
Pick a file, check the preview, tap Install; Android shows its own window.

## 3. Set up wireless debugging once (no computer)
Android 11+, needs Wi-Fi. Turn on Developer options (Settings › About › tap Build number seven times) and **Wireless debugging**. Samsung: Settings › Developer options › Wireless debugging. Pixel: Settings › System › Developer options › Wireless debugging. In the app, Settings › Wireless debugging › Pair with a code.

## 4. Shizuku / root
With Shizuku, just allow it in the app's settings. On a rooted phone, grant root with "su".

## 5. When developer verification blocks it
Continue over way 3/4. Turn on Settings › "Always take the unchecked way when blocked" to switch over automatically.

## 6. The advanced flow
A one-time device setup lets unverified apps install: enable Developer options, wait one day, confirm with fingerprint/PIN, then keep it on for 7 days or indefinitely. The app's "Developer verification" page has a shortcut.

## 7. Install from a PC
No Wi-Fi, or Android 10 or older? `adb install --user 0 "app.apk"`.

## 8. Samsung Auto Blocker
Samsung's Auto Blocker can stop sideloaded installs and debugging. Turn it off in Settings › Security and privacy › Auto Blocker. This app does not change it.

## 9. Keep, go back, export
Keep the current version in the Vault before updating so you can go back. Export to move to another device or to save copies before the rules change.

## 10. Risky settings and undo
On the Developer verification page › Risky settings you can turn off Play Protect's install scan and the verifier (three warnings + a typed sentence). While something is off, a banner stays on the main screen and 'Put it all back' undoes it. The verifier needs wireless debugging, Shizuku or root both to go off and to come back. If the app can't do it, use a PC; 'Show the PC command' in the app has this phone's real package name:
```
adb shell settings put global package_verifier_user_consent 1
adb shell pm enable --user 0 com.google.android.verifier
```

## 11. Common errors
- "Allow installing apps": do step 1.
- "Different signature": remove the old app first (its data is erased).
- "Parts are missing": open the whole bundle (.apks/.xapk/.apkm).

## 12. Undo everything, then remove the app
If you used Risky settings, tap "Put it all back" first, then uninstall JustInstallrn in phone Settings.

## FreeDroidWarn
This app's verification notice comes from woheller69's open-source library **FreeDroidWarn** (Apache-2.0). App developers: add it; everyone else: star it — <https://github.com/woheller69/FreeDroidWarn>
