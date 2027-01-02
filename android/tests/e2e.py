"""에뮬레이터에서 실제 설치 시험:  python e2e.py <앱.apk> <시험 앱 폴더> <화면 나올 폴더> [adb]
환경 변수 EMU 의 에뮬레이터에만 붙음. 확인 창은 글자를 찾아 누름."""
import subprocess, sys, re, time, os
S = os.environ["EMU"]; P = "com.namulabs.justinstallrn.test"; D = "com.namulabs.demo"; env = dict(os.environ, MSYS_NO_PATHCONV="1"); bad = 0
def adb(*a, t=60): return subprocess.run(["adb", "-s", S, *a], capture_output=True, timeout=t, env=env).stdout.decode("utf8", "replace")
def sh(c, t=60): return adb("shell", c, t=t)
def do(k, *a): sh(f"am broadcast --receiver-foreground -n {P}/com.namulabs.justinstallrn.DebugReceiver --es do {k} " + " ".join(a)); time.sleep(.4)
def state():
    adb("logcat", "-c"); do("state"); time.sleep(.4); return next((l.split("JIT", 1)[1] for l in reversed(adb("logcat", "-d", "-s", "JIT").splitlines()) if "busy=" in l), "")
def nodes():
    for _ in range(8):   # 바쁠 때는 화면을 못 읽고 빈손으로 오기도 함
        r = nodes1()
        if r: break
        time.sleep(1)
    return r
def nodes1():
    x = adb("exec-out", "uiautomator", "dump", "/dev/tty"); r = []
    for m in re.finditer(r"<node [^>]*>", x):
        g = lambda k: (re.search(k + r'="([^"]*)"', m.group(0)) or [0, ""])[1]; b = list(map(int, re.findall(r"-?\d+", g("bounds")))); r.append((g("text") or g("content-desc"), b, g("package")))
    return r
def tap(*names, tries=10, pkg=None):
    for _ in range(tries):
        for t, b, p in nodes():
            if t.lower() in [n.lower() for n in names] and (pkg is None or pkg in p): sh(f"input tap {(b[0]+b[2])//2} {(b[1]+b[3])//2}"); return True
        time.sleep(.7)
    return False
def confirm(): return tap("Install", "Update", "Update anyway", "Reinstall", "OK", pkg="packageinstaller")
def protect():
    """설치를 누른 뒤 Play 프로텍트가 '앱을 Google 에 보내 검사할까요?' 라고 물으면 보내지 않음 (답이 없으면 설치는 끝나지 않음)"""
    n = [x for x in nodes() if "vending" in x[2]]
    if not any("Play Protect" in x[0] for x in n): return False
    if not any("Install without scanning" in x[0] for x in n): tap("More details", pkg="vending", tries=2); time.sleep(1); n = nodes()
    b = next((x[1] for x in n if "Install without scanning" in x[0]), None)
    if b: sh(f"input tap {(b[0]+b[2])//2} {b[3]-26}"); print("     (Play Protect asked for a scan: declined)", flush=True)
    return bool(b)
def finish(t=60):
    for k in range(t):
        s = state()
        if k > 0 and "WORK:" in s: protect()
        if "WAIT:" not in s and "WORK:" not in s and "jobs=[]" not in s: return s
        time.sleep(1)
    return s
def opened():
    for _ in range(30):
        s = state()
        if "busy=null" in s and ("open=1" in s or "err=null" not in s): return s
        time.sleep(.5)
    return s
def check(name, ok, info=""):
    global bad; bad += not ok; print(("ok   " if ok else "FAIL ") + name + ("" if ok else "   " + str(info)[:600]), flush=True)
def ver(p=D): m = re.search(r"versionCode=(\d+)", sh(f"dumpsys package {p}")); return int(m.group(1)) if m else 0
def run(p=D):
    adb("logcat", "-c"); sh(f"am force-stop {p}; am start -W -n {p}/com.namulabs.demo.MainActivity"); time.sleep(1); l = [x for x in adb("logcat", "-d", "-s", "DEMO").splitlines() if "DEMO " in x]; sh(f"am force-stop {p}"); front(); return l[-1].split("DEMO", 2)[-1] if l else ""
def front(): sh(f"am start -W -n {P}/com.namulabs.justinstallrn.MainActivity"); time.sleep(.5)
def shot(n): open(os.path.join(out, n + ".png"), "wb").write(subprocess.run(["adb", "-s", S, "exec-out", "screencap", "-p"], capture_output=True).stdout)
def go(f, *opts, way=None, ask=True):
    front(); do("open", f"--es f {f}"); s = opened()
    if way: do("way", f"--es w {way}")
    if opts: do("opts", *opts)
    s = state(); do("go")
    if ask: confirm()
    return s, finish()

app, demo, out = sys.argv[1:4]; mode = sys.argv[4:]; os.makedirs(out, exist_ok=True)
sh("for p in com.namulabs.playnow com.namulabs.playnow.debug; do pm disable-user --user 0 $p; done; for a in animator_duration_scale window_animation_scale transition_animation_scale; do settings put global $a 0; done; settings put system accelerometer_rotation 0; settings put system user_rotation 0; settings put secure immersive_mode_confirmations confirmed")
print(adb("install", "--user", "0", "-r", app, t=180).strip()); sh(f"pm grant --user 0 {P} android.permission.POST_NOTIFICATIONS; appops set {P} REQUEST_INSTALL_PACKAGES allow; pm uninstall --user 0 {D}; pm uninstall --user 0 {D}.copy")
front(); time.sleep(2); do("ui", "--es lang en"); d = f"/sdcard/Android/data/{P}/files/"; sh("mkdir -p " + d)
for f in os.listdir(demo):
    if f.startswith("demo-"): adb("push", os.path.join(demo, f), d + f)
if "normal" in mode or not mode:
    s, r = go("demo-1.0.apk"); check("normal: new install", "DONE" in r and ver() == 1, r); x = run(); check("demo 1.0 runs", "v=1.0/1" in x, x)
    s, r = go("demo-2.0.xapk"); check("normal: split update", "DONE" in r and ver() == 2, r); check("picked parts", "config.x86_64" in s and "config.hdpi" not in s, s); check("old version kept", D + ":1" in r, r); x = run(); check("split demo runs, data stays", "v=2.0/2" in x and "runs=2" in x, x); print("     obb:", sh(f"ls -l /sdcard/Android/obb/{D}").strip()[-90:], "|", r[r.find("jobs="):][:200])
    print("     silent:", "needs a tap" if "" else sh(f"dumpsys package {D} | grep -m1 installerPackageName").strip())
    s, r = go("demo-2.0.apk", ask=False); check("normal: update without asking", "DONE" in r, r)
    front(); do("open", "--es f demo-1.0.apk"); s = opened(); check("normal: downgrade is flagged", "STOP/FRESH" in s, s); shot("downgrade")
    do("open", "--es f demo-2.0-other.apk"); s = opened(); check("other signer is flagged", "STOP/FRESH" in s, s)
    do("open", "--es f demo-test.apk"); s = opened(); check("test build is flagged", "STOP/MODIFY" in s, s)
    front(); do("open", "--es f demo-2.0.apks"); opened(); do("plan", f"--es pkg {D}.copy"); s = state(); check("changed copy has no blocks", "STOP" not in s, s); do("go"); confirm(); r = finish(90); check("changed copy installs next to it", "DONE" in r and ver(D + ".copy") == 99 and ver() == 2, r)
    x = run(D + ".copy"); check("changed copy runs", "v=9.9/99" in x and "label=Changed demo" in x and "id=true" in x and "app=true" in x, x); print("    ", x.strip()); check("camera is gone", "android.permission.CAMERA" not in sh(f"dumpsys package {D}.copy"))
    front(); do("kept", f"--es pkg {D} --ei code 1"); opened(); do("opts", "--ez fresh true"); do("go"); tap("OK", "Uninstall", "Delete", pkg="packageinstaller"); time.sleep(1); confirm(); r = finish(); check("normal: back to 1.0 after removing", "DONE" in r and ver() == 1, r)
    do("remove", f"--es pkg {D}", "--es w NORMAL"); tap("OK", "Uninstall", pkg="packageinstaller"); time.sleep(2); check("normal: remove", ver() == 0 or "installed=false" in sh(f"dumpsys package {D}"))
if "fail" in mode:   # 막히는 까닭이 사람 말로 나오는지 (미리 보기의 경고를 지나쳐 Android 가 직접 거절하게 함), 그만두기, 앱이 꺼진 뒤
    do("ui", "--es lang ko"); why = lambda r: r[r.find("jobs="):r.find("hist=")].strip()
    def bad_install(name, f, *words, seen=None):
        s, r = go(f); w = why(r); check(name, ":FAIL:" in w and any(x in w for x in words), w); print("     " + w.strip())
    go("demo-2.0.apk"); check("start: 2.0", ver() == 2)
    bad_install("other signature", "demo-2.0-other.apk", "서명이 다릅니다"); bad_install("downgrade", "demo-1.0.apk", "더 새 버전이"); check("still 2.0", ver() == 2)
    sh(f"pm uninstall --user 0 {D}")
    for n, cut in (("half", slice(0, 20000)), ("mid", None)):
        b = bytearray(open(os.path.join(demo, "demo-1.0.apk"), "rb").read())
        if cut: b = b[cut]
        else: i = b.index(b"classes.dex") + 200; b[i:i+64] = bytes(x ^ 255 for x in b[i:i+64])
        t = os.path.join(out, f"demo-{n}.apk"); open(t, "wb").write(b); adb("push", t, d + f"demo-{n}.apk"); os.remove(t); front(); do("open", f"--es f demo-{n}.apk"); s = opened(); e = re.search("err=(.*?) open=", s); print("     damaged", n, "|", e and e.group(1), "|", re.search("issues=(.*?) way", s).group(1))
        if "open=1" in s: check("damaged file is flagged", "STOP" in s, s); do("go"); confirm(); r = finish(); check("damaged file refused in words", ":FAIL:" in r and any(x in why(r) for x in ("깨졌", "서명이 없", "읽지 못")), why(r)); print("     " + why(r))
        else: check("damaged file is refused at once", "깨졌" in s, s)
        do("ui", "--es lang ko")
    front(); do("open", "--es f demo-1.0.apk"); opened(); free = int(sh("df -k /data | tail -1").split()[3]); print("     free KB", free); sh(f"fallocate -l {free - 30000}K /data/local/tmp/fill; fallocate -l 60M /data/local/tmp/fill2; dd if=/dev/zero of=/data/local/tmp/fill3 bs=1M count=200 2>/dev/null", t=120); print("     left KB", sh("df -k /data | tail -1").split()[3])
    do("go"); r = finish(); check("no space: said in words", "모자랍니다" in why(r), why(r)); print("     " + why(r)); print("     left KB before opening", sh("df -k /data | tail -1").split()[3]); do("open", "--es f demo-2.0.xapk"); s = opened(); check("no space: opening says so", "모자랍니다" in s, s); sh("rm /data/local/tmp/fill*")
if "cancel" in mode:
    def start(f="demo-1.0.apk"): sh(f"am force-stop {P}; pm uninstall --user 0 {D}"); front(); time.sleep(2); do("ui", "--es lang en"); do("open", f"--es f {f}"); opened(); do("way", "--es w NORMAL"); do("go"); time.sleep(2.5)
    def mine(): return len([l for l in sh("dumpsys package installs | sed '/Historical/,$d'").splitlines() if "installerPackageName=" + P in l])
    def end(name, *words): r = finish(12); n = mine(); check(name, ":FAIL:" in r and any(w in r for w in words) and D not in sh(f"pm list packages --user 0 {D}") and n == 0, r); print("     " + r[r.find("jobs="):][:240], "| open sessions:", n)
    start(); check("a session waits", mine() == 1, mine()); tap("Cancel", pkg="packageinstaller"); end("Cancel in the install window", "cancelled")
    start(); sh("input keyevent BACK"); end("Back in the install window", "cancelled")
    start(); sh("input keyevent HOME"); time.sleep(1.5); front(); time.sleep(1); shot("waiting"); check("after Home the question is still there", tap("Cancel", pkg="packageinstaller")); end("cancelled after coming back", "cancelled")
    start(); confirm(); time.sleep(3); check("Play Protect asks", tap("Don't install app", pkg="vending", tries=8)); end("'Don't install app' in Play Protect", "cancelled", "Play Protect")
    start(); confirm(); time.sleep(4); sh("input keyevent HOME"); time.sleep(1.5); front(); time.sleep(2); n = [x[0] for x in nodes() if x[0]]; s = state(); check("Home during the Play Protect question: still asked, or ended", "Google Play Protect" in n or "WORK" not in s, (n[:5], s)); print("     ", n[:2]); sh("input keyevent BACK")
    start(); do("die"); time.sleep(2); print("     after the app was killed:", [x[0] for x in nodes() if x[0]][:4]); confirm(); time.sleep(4); protect(); time.sleep(4); front(); s = state(); check("app killed while asking: the answer still installs and is recorded", ver() == 1 and "installed=true" in sh(f"dumpsys package {D}") and "jobs=[]" in s, s); do("ui", "--es tab history"); time.sleep(1); check("history has it", any(x[0].startswith("Installed 1.0") for x in nodes()), [x[0] for x in nodes() if x[0]][:9]); do("ui", "--es tab install")
    s, r = go("demo-1.0.apk", way="NORMAL"); check("and installs afterwards", "DONE" in r and ver() == 1, r)
if "stop" in mode:   # 앱 안의 단계에서 그만두기 (시험 앱이 작아 금방 지나가므로 미리 눌러 둠)
    do("ui", "--es lang en"); s, r = go("demo-1.0.apk"); check("stop: 1.0 is there", ver() == 1, r)
    for name, at, plan in (("getting ready", "Getting", 0), ("keeping the old version", "Keeping", 0), ("changing the app", "Changing", 1), ("writing", "Installing", 0)):
        front(); do("open", "--es f demo-2.0.xapk"); opened()
        if plan: do("plan", f"--es pkg {D}")
        do("go", f"--es stop {at}"); time.sleep(1.5); r = finish(10); check("stop while " + name, ":FAIL:The install was cancelled" in r and ver() == 1, r)
    s, r = go("demo-2.0.xapk"); check("stop: works afterwards", "DONE" in r and ver() == 2, r)
if "users" in mode:   # 업무 프로필: 기본 사용자의 설치가 넘어가지 않고, 그 안의 JustInstallrn 은 거절
    u = re.search(r"id (\d+)", sh("pm create-user --profileOf 0 --managed work") or ""); u = u and u.group(1); print("     work profile", u); sh(f"am start-user -w {u}", t=90)
    sh(f"pm uninstall {D}"); s, r = go("demo-1.0.apk"); has = lambda k: D in sh(f"pm list packages --user {k} {D}"); check("installed for user 0 only", "DONE" in r and has(0) and not has(u), r)
    s, r = go("demo-2.0.xapk"); check("update stays in user 0", "DONE" in r and has(0) and not has(u), r)
    sh(f"pm install-existing --user {u} {P}; appops set --user {u} {P} REQUEST_INSTALL_PACKAGES allow; am start -W --user {u} -n {P}/com.namulabs.justinstallrn.MainActivity"); time.sleep(3); sh(f"am broadcast --user {u} --receiver-foreground -n {P}/com.namulabs.justinstallrn.DebugReceiver --es do ui --es lang en"); time.sleep(1.5); shot("workprofile"); check("work profile: says it doesn't install here", any("separate space" in x[0] for x in nodes()), [x[0] for x in nodes()][:8])
    sh(f"pm remove-user {u}")
if "adb" in mode:
    s = state(); check("connected to own wireless debugging", "adb=true" in s, s)
    s, r = go("demo-1.0.apk", "--ez grant true --es inst com.android.settings --ez compile true", way="ADB", ask=False); check("adb: silent install", "ADB:DONE" in r and ver() == 1, r); dp = sh(f"dumpsys package {D}"); check("adb: permissions granted", "android.permission.CAMERA: granted=true" in dp); check("adb: installer name", "installerPackageName=com.android.settings" in dp, re.findall("installer.*", dp)[:3]); run()
    s, r = go("demo-2.0.xapk", way="ADB", ask=False); check("adb: split update + OBB", "ADB:DONE:," in r.replace("]", ",") and ver() == 2, r); check("adb: obb", "main.2" in sh(f"ls /sdcard/Android/obb/{D}"))
    s, r = go("demo-1.0.apk", "--ez down true", way="ADB", ask=False); print("     downgrade over data:", ver(), r[r.find("jobs="):][:220])
    s, r = go("demo-test.apk", "--ez test true", way="ADB", ask=False); check("adb: test build", "DONE" in r and ver() == 3, r)
    do("remove", f"--es pkg {D}", "--es w ADB", "--ez data true"); time.sleep(3); s, r = go("demo-test.apk", "--ez test true", way="ADB", ask=False); x = run(); print("     data kept after removing:", x.strip()[-120:])
    s, r = go("demo-old.apk", way="ADB", ask=False); check("adb: old target is refused in words", "FAIL" in r, r); s, r = go("demo-old.apk", "--ez old true --ez fresh true", way="ADB", ask=False); check("adb: old target with the option", "DONE" in r, r)
if any(m.startswith("once") for m in mode):   # 설치할 때만 디버깅 켜기: 먼저 짝지어져 있어야 함 (Wi-Fi 도)
    do("ui", "--es lang en"); G = lambda k: sh(f"settings get global {k}").strip(); field = lambda s, k: (re.search(rf"\b{k}=(\S*)", s) or [0, "?"])[1]
    def put(dev, wifi): sh(f"settings put global adb_wifi_enabled {wifi}; settings put global development_settings_enabled {dev}"); time.sleep(1.5)
    def now(): return (G("development_settings_enabled"), G("adb_wifi_enabled"))
    def note(): return [l.strip() for l in sh("dumpsys notification --noredact | grep -A60 'pkg=" + P + "' | grep -E -m2 'android.title|android.text='").splitlines()]
    def wait(want, t=20):
        a = time.time()
        while time.time() - a < t:
            if now() == want: return round(time.time() - a, 1)
            time.sleep(.3)
        return None
    def begin(f, *extra, opts=()):
        front(); do("open", f"--es f {f}"); opened(); do("way", "--es w ADB")
        if opts: do("opts", *opts)
        do("go", *extra)
    def mid():
        """설치하는 단계에 들어설 때까지 (그 단계에서 slow 만큼 멈춰 있음)"""
        for _ in range(40):
            s = state()
            if "adb=true" in s and "WORK" in s: break
            time.sleep(.3)
        return now()
    def closed(): time.sleep(1); s = state(); return field(s, "port") == "false" and field(s, "on") == "false"
    def fresh(): sh(f"pm uninstall --user 0 {D}")
if "once-ask" in mode:   # 이 Wi-Fi 를 아직 '항상 허용' 하지 않았을 때 하는 시험 (한 번만 허용해 둔 상태에서 시작)
    front(); time.sleep(1); shot("once-dialog-en"); do("ui", "--es lang ko"); time.sleep(1); shot("once-dialog-ko"); do("ui", "--es lang en"); time.sleep(1); check("asks after the pairing", tap("Only while installing", tries=3), [x[0] for x in nodes()][:9]); time.sleep(4); s = state(); check("right given, switched off at once", field(s, "once") == "true" and field(s, "can") == "true" and now() == ("1", "0"), (s, now())); check("port closed", closed(), state())
    put(0, 0); begin("demo-1.0.apk"); time.sleep(6); s = state(); n = [x[0] for x in nodes() if x[0]]; print("     window:", n[:3]); check("network question: step says so", "Always allow" in s, s); shot("once-allow")
    check("Stop while it asks", True); do("stop"); r = finish(10); check("stopped, nothing installed", "cancelled" in r and ver() == 0, r); check("back to off", now() == ("0", "0"), now())
    check("late answer", tap("Allow", tries=3), nodes()[:6]); time.sleep(2.5); check("late answer doesn't leave it on", now() == ("0", "0"), now())
    begin("demo-1.0.apk"); time.sleep(4); tap("Always allow on this network", tries=3); time.sleep(1.5); shot("once-always"); tap("Allow", tries=3); r = finish(); check("installs after allowing", "ADB:DONE" in r and ver() == 1, r); check("back to off afterwards", now() == ("0", "0") and closed(), (now(), state()))
if "once" in mode:
    for dev, wifi in ((0, 0), (1, 0), (1, 1)):
        put(dev, wifi); was = now(); fresh(); begin("demo-1.0.apk", "--ei slow 14000"); m = mid(); no = note(); s = state()
        if (dev, wifi) == (0, 0): print("     notification:", no); check("notification says it is on", any("on while installing" in x for x in no), no); shot("once-installing")
        r = finish(); check(f"before={was}: on during the install", m == ("1", "1") and "WORK" in s, (m, s)); check(f"before={was}: installed, same state after", "ADB:DONE" in r and ver() == 1 and now() == was, (r, now()))
        if not wifi: check("port closed", closed(), state())
    put(0, 0); begin("demo-2.0.xapk"); r = finish(); check("split update", "DONE" in r and ver() == 2 and now() == ("0", "0"), (r, now()))
    fresh(); begin("demo-old.apk"); r = finish(); check("failure: refused by Android, off again", ":FAIL:" in r and now() == ("0", "0") and closed(), (r, now()))
    begin("demo-1.0.apk", "--es stop Installing"); r = finish(); check("cancel: off again", "cancelled" in r and ver() == 0 and now() == ("0", "0") and closed(), (r, now()))
    begin("demo-1.0.apk", "--ei slow 14000"); m = mid(); check("cancel in the middle: was on", m == ("1", "1"), m); do("stop"); r = finish(); check("cancel in the middle: off again", "cancelled" in r and ver() == 0 and now() == ("0", "0"), (r, now()))
if "once" in mode or "once-row" in mode:
    put(0, 0); fresh(); sh("rm -f /sdcard/w.txt; setsid nohup sh -c 'for i in $(seq 200); do x=$(settings get global adb_wifi_enabled); echo $x; sleep .2; done > /sdcard/w.txt' >/dev/null 2>&1 </dev/null &"); begin("demo-1.0.apk", "--ei slow 6000"); time.sleep(1); do("open", "--es f demo-2.0.xapk"); opened(); do("way", "--es w ADB"); do("go"); r = finish(); time.sleep(1); check("two installs in a row", r.count("ADB:DONE") == 2 and ver() == 2 and now() == ("0", "0"), (r, now())); time.sleep(25); w = "".join(sh("cat /sdcard/w.txt").split()); check("... share one session", len(re.findall("1+", w)) == 1, w)
    do("remove", f"--es pkg {D}", "--es w ADB"); time.sleep(6); check("removing: gone and off again", ver() == 0 and now() == ("0", "0"), now())
if "once-kill" in mode:
    put(0, 0); fresh()
    begin("demo-1.0.apk", "--es die Installing"); time.sleep(2); a = now(); t = wait(("0", "0"), 200); check(f"app killed in the middle: off again by itself after {t} s", t is not None, now()); front(); check("port closed", closed(), state())
if "once-force" in mode:
    put(0, 0); fresh()
    begin("demo-1.0.apk", "--ei slow 14000"); a = mid(); sh(f"am force-stop {P}"); time.sleep(3); b = now(); front(); t = wait(("0", "0")); check("force stop: off when the app is opened next", a == ("1", "1") and t is not None and closed(), (a, b, t)); print("     after force stop, before opening:", b)
if "once-update" in mode:
    put(0, 0); fresh()
    begin("demo-1.0.apk", "--ei slow 14000"); a = mid(); adb("install", "--user", "0", "-r", app, t=180); t = wait(("0", "0")); check(f"this app updated in the middle: off after {t} s", a == ("1", "1") and t is not None, (a, now()))
if "once-user" in mode:
    put(0, 0); fresh()
    begin("demo-1.0.apk", "--ei slow 14000"); mid(); sh("settings put global adb_wifi_enabled 0"); time.sleep(1); sh("settings put global adb_wifi_enabled 1"); r = finish(); time.sleep(1); check("switched on by the user meanwhile: left on", now() == ("1", "1") and field(state(), "on") == "false", (now(), r)); print("    ", r[r.find("jobs="):][:200])
if "once-nowifi" in mode:
    put(0, 0); fresh(); sh("svc wifi disable"); time.sleep(4); begin("demo-1.0.apk"); confirm(); r = finish(); check("no Wi-Fi: normal window, said why", "NORMAL:DONE:Wireless debugging needs Wi-Fi" in r and ver() == 1 and now() == ("0", "0"), (r, now())); print("    ", r[r.find("jobs="):][:240])
    begin("demo-1.0.apk", opts=("--ez grant true",)); r = finish(); check("no Wi-Fi + shell-only option: refused in words", ":FAIL:" in r and "nothing was installed" in r, r); front(); shot("once-nowifi"); sh("svc wifi enable"); time.sleep(12)
if "once-back" in mode:
    if "can=false" in state(): put(1, 1); front(); time.sleep(4); do("once"); time.sleep(5)
    put(0, 0); check("has the right", "can=true" in state(), state()); do("giveback"); time.sleep(12); a = now(); front(); s = state(); check("right given back, everything off", field(s, "can") == "false" and field(s, "once") == "false" and a == ("0", "0"), (s, a))
print("bad", bad); sys.exit(bool(bad))
