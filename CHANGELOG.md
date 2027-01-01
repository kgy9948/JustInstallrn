# JustInstallrn

## 0.10.4 (2027-01-01)
- **무선 디버깅으로 이 폰에 연결할 때의 보안을 손봤습니다.** 전에는 폰의 다른 앱이 무선 디버깅인 척 대답해도 JustInstallrn 이 알아채지 못할 수 있었습니다. 이제 무선 디버깅은 암호화된 연결만 받아들이고, 암호화 없이 대답하면 연결하지 않습니다
- 정해진 모양의 확인 요청에만 답하고, 꾸며 낸 길이나 파일 이름을 받으면 연결을 끊습니다
- 대답하지 않는 연결을 닫을 때 앱이 멈춰 기다리던 것을 고쳤습니다
- 다시 짝짓지 않아도 됩니다

---
- **Safer connection to this phone over wireless debugging.** Another app on the phone could answer as if it were wireless debugging, and JustInstallrn might not have noticed. Wireless debugging is now only accepted encrypted; an answer without encryption is refused
- Only a proper sign-in request is answered, and made-up lengths or file names end the connection
- Closing a connection that no longer answers could make the app wait. Fixed
- You don't need to pair again

## 0.10.3 (2026-12-27)
- **개발자 확인에 막히면 그대로 알려 드립니다.** 전에는 'Play 프로텍트가 막음'으로 잘못 나왔습니다. 인터넷이 없어서 확인하지 못한 경우와 까닭을 알 수 없는 경우도 따로 알려 드립니다
- **막힌 앱을 한 번 눌러 이어서 설치.** 무선 디버깅, Shizuku, 루트 가운데 준비된 방법마다 단추가 나오고, 없으면 준비하는 법을 보여 줍니다
- **'막히면 검사받지 않는 길로 알아서' 설정을 없앴습니다.** Android 는 앱을 막을 때마다 창을 띄우는데, 그 창에서 직접 취소하신 것과 가릴 수 없기 때문입니다. 이제 다른 방법으로 넘어가는 일은 직접 누르셨을 때만 일어납니다
- **설치 세트와 여러 앱**: 설치하기 전에 앱마다 서명, 버전, 새로 늘어난 권한을 한 화면에 보여 줍니다
- 위험한 설정의 확인 문장은 붙여 넣을 수 없고 직접 입력해야 합니다
- Android 의 고급 절차 화면을 바로 엽니다. 그런 화면이 없는 폰에서는 어디에 있는지 알려 드립니다
- 같은 버전인데도 권한이 늘었다고 나오던 것, 긴 실패 설명이 잘리던 것을 고쳤습니다
- 앱과 설명서의 글을 읽기 쉽게 다듬고, 앱 페이지를 새로 만들었습니다

---
- **A refusal by developer verification is named as that.** It used to say "Blocked by Play Protect". A missing internet connection and an unknown reason are told apart too
- **Carry on with one tap.** A blocked app shows a button for each way that is ready (wireless debugging, Shizuku, root), or how to set one up
- **Removed the setting "Always take the unchecked way when blocked".** Android shows a window for every refusal, and the app cannot tell that apart from you cancelling in it. Another way is now only used when you tap it
- **Install sets and several apps**: signer, version and new permissions of every app on one screen before installing
- The sentence for the risky settings can't be pasted any more; it has to be typed
- Opens Android's advanced flow directly, or says where to find it
- Fixed: "new permissions" shown for the very same version, and long failure texts being cut off
- Clearer wording in the app and the guide, and a new app page

## 0.10.2 (2026-12-27)
- **고침: 꺼 둔 '시스템 개발자 검증 서비스'를 앱에서 다시 켤 수 없던 문제.** 0.10.0 과 0.10.1 에서 껐다면 새 버전을 처음 열 때 알아보고 띠로 알려 드립니다. '모두 되돌리기'를 누르면 도로 켜집니다. 켤 때는 무선 디버깅, Shizuku, 루트 가운데 하나가 필요합니다
- 무선 디버깅으로 이 스위치를 누르면 앱이 꺼지던 문제도 고쳤습니다
- 끄기 전에 다시 켤 수 있는지 먼저 시험합니다. 되지 않으면 끄지 않습니다. 마지막 경고에는 PC 에서 되돌리는 명령이 이 폰의 실제 이름으로 나옵니다
- 끄거나 켠 뒤에는 폰의 상태를 다시 읽고, 정말 바뀌었을 때만 바뀌었다고 말합니다
- 저절로 되돌리는 시간은 앱이 꺼져 있거나 폰을 다시 켜도 지켜집니다. 그때 연결할 길이 없으면 알림으로 알리고, 거기서 바로 다시 해 볼 수 있습니다
- 되돌리면 Play 프로텍트 값도 끄기 전 그대로 돌아갑니다

---
- **Fixed: once switched off, the system developer verifier could not be switched back on from the app.** If you turned it off in 0.10.0 or 0.10.1, the new version notices at its first start and shows a banner; 'Put it all back' turns it on again. That needs wireless debugging, Shizuku or root
- Fixed: the app closed when this switch was used over wireless debugging
- Before switching off, the app now tests that it can switch back on. If not, nothing is changed. The last warning shows the PC command with this phone's real package name
- After every change the app reads the phone's state again and only says "done" when it really changed
- The timer now also works when the app is closed or the phone restarts. If there is no way to connect at that moment, a notification says so and lets you try again
- Putting things back also restores the Play Protect values you had before

## 0.10.1 (2026-12-27) — 첫 공개 버전 / first public release
- **Android 개발자 확인 페이지**: 이 폰의 지금 상태(Android 판·검증 서비스·Play 프로텍트·나라), 날짜와 출처가 있는 연표를 보여 줍니다.
- **막혀도 이어서 설치**: Google 의 개발자 확인으로 막히면 검사받지 않는 길(무선 디버깅·Shizuku·루트)로 이어 갑니다. 설정으로 자동 전환, 고급 절차 안내와 PC 명령도 넣었습니다.
- **반대 글과 처음 쓰는 분을 위한 안내**를 앱 안에 넣었습니다.
- **위험한 설정(기본 꺼짐)**: 꼭 필요한 사람을 위해 Play 프로텍트 설치 검사와 시스템 개발자 검증 서비스를 끄는 스위치. 세 번 경고하고 문장을 직접 입력해야 켜지며, 한 번에 되돌릴 수 있고 저절로 되돌리는 시간도 고를 수 있습니다. **검증 서비스를 꺼 둔 채 설치가 실패하면 앱이 알아서 도로 켜고 알려 줍니다.** 모두 본인 책임입니다.
- **규칙이 바뀌기 전에**(보관함): 스토어에서 받지 않고 직접 설치한 앱을 한꺼번에 보관하고, '폰 백업' 설치 세트로 되돌립니다. 공간 확인과 실패 목록도 보여 줍니다.
- **삼성 '보안 위험 자동 차단' 안내 카드**: 무엇인지 설명만 하고, 설정은 바꾸지 않습니다.
- 이제 공개 앱입니다. 앱 안에서 새 버전을 확인하고 받습니다(해시 확인). FreeDroidWarn 을 널리 알립니다.
- (0.10.0 은 비공개 베타였습니다. 0.10.0 에서 올리면 꺼 두었던 위험한 설정 상태를 알아보고 '모두 되돌리기'를 띄웁니다.)

---
- **Developer verification page**: this phone's current state (Android, verifier service, Play Protect, country) and a timeline with dates and source.
- **Install even when blocked**: when Google's developer verification blocks an install, continue over an unchecked way (wireless debugging, Shizuku, root), optionally automatically; with the advanced flow explained and a PC command.
- **Before the rules change** (Vault): keep every sideloaded (non-store) app in one go and bring them back with a 'Phone backup' install set; with a free-space check and a list of what failed.
- **Samsung Auto Blocker info card**: explains it; changes nothing.
- **Risky settings** now auto-restore the verifier and say so if an install fails while it is off.
- First public release. 0.10.0 was a private beta; updating from it recognises any risky setting left on and offers 'Put it all back'.
- **A protest text and a first-time guide** are now in the app.
- **Risky settings (off by default)**: for those who need it, switches to turn off Play Protect's install scan and the system developer verifier. They require three warnings and a typed sentence, can be put back with one tap, and can switch back by themselves after a chosen time. You do this at your own risk.
- Now a public app: it checks for and downloads updates in-app (hash-checked). It promotes FreeDroidWarn.


## 0.9.3 (2026-12-26)
- 앱을 켜면 Google 의 'Android 개발자 확인' 제도를 알려 주는 안내가 나옵니다. 이번만 닫기 · 다음 업데이트까지 닫기 · 평생 보지 않기 중에서 고르고, 설정에서 다시 볼 수 있습니다

---
- A notice about Google's Android developer verification appears when the app opens. Close it once, until the next update or for good; Settings can bring it back

## 0.9.2 (2026-12-25)
- 새 아이콘과 새 시작 애니메이션, 새 포인트 색. 설정과 보관함은 그대로 이어집니다
- **업데이트한 뒤 다시 켜기** (설정 › 업데이트): 새 버전으로 바뀐 뒤 앱을 다시 열어 줍니다. 폰이 막으면 알림으로 알려 드립니다

---

- New icon, new startup animation and a new accent colour. Your settings and vault stay as they are
- **Reopen after updating** (Settings › Updates): opens the app again once the new version is in. If the phone blocks it, you get a notification

## 0.9.1
- 설치할 때만 디버깅 켜기: 설치를 시작할 때 무선 디버깅을 켜고, 끝나면 켜기 전 상태로 되돌립니다. 실패 · 취소 · 앱이 꺼짐 · 다시 시작에도 되돌리고, 직접 켜 두신 것은 건드리지 않습니다. 짝지은 뒤 한 번 묻고, 설정 › 설치하는 길에서 바꿉니다
- 켜져 있는 동안 알림과 설치 화면에 보이고, 최근에 언제 몇 초 켰는지 설정에 남습니다
- Wi-Fi 가 없거나 폰이 막으면 까닭을 알리고 Android 의 설치 창으로 이어 갑니다

---

- Debugging only while installing: wireless debugging comes on when an install starts and goes back to how it was afterwards, also after a failure, a cancel, the app being closed or a restart. If you turned it on yourself it stays on. Asked once after pairing; change it in Settings › How it installs
- While it's on, a notification and the install screen say so, and Settings shows when it was on and for how long
- Without Wi-Fi, or if the phone blocks it, the app says why and uses Android's install window

## 0.9.0
- 첫 시험 버전: 앱 파일 열기와 미리 보기, 일반 · 무선 디버깅 · Shizuku · 루트 설치, 바꿔서 설치, 보관함과 설치 세트, 기록과 되돌리기
- 폰의 기본 사용자에게만 설치 (업무 프로필 · 듀얼 앱 · 보안 폴더 안에서는 거절)
- 아직 시험하지 못한 것: Shizuku · 루트, 실제 폰

---

- First test version: open and preview app files; normal, wireless debugging, Shizuku and root installs; change before installing; vault and install sets; history with undo
- Installs for the main user only (refuses inside a work profile, dual-app space or secure folder)
- Not tested yet: Shizuku and root, real phones
