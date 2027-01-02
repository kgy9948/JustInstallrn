"""0.11.0 에뮬레이터 시험: 이사 꾸러미 · 보관함 점검 · 흉내 낸 이름 · 전에 본 서명 · 실패하면 옛 앱을 도로:  python e2e_move.py <앱.apk> <시험 앱 폴더> <화면 폴더>"""
import sys, zipfile, io
sys.argv = sys.argv[:4] + ["none"]
exec(open(__file__.replace("e2e_move.py", "e2e.py"), encoding="utf8").read().split('if "normal" in mode')[0])
_go = go
def go(f, *o, **k):
    s, r = _go(f, *o, **k)
    for _ in range(4):
        if "WORK:" not in r: break
        confirm(); protect(); r = finish(30)
    return s, r
def vwork(t=60):
    for _ in range(t):
        adb("logcat", "-c"); do("vwork"); time.sleep(.3); l = next((x.split("JIT", 1)[1] for x in reversed(adb("logcat", "-d", "-s", "JIT").splitlines()) if "vwork=" in x), "")
        if "vwork=null" in l: return l
        time.sleep(1)
    return l
def hints(): adb("logcat", "-c"); do("hints"); time.sleep(.3); return next((x for x in reversed(adb("logcat", "-d", "-s", "JIT").splitlines()) if "hints=" in x), "")
def uninstall(p=D): sh(f"pm uninstall --user 0 {p}")
def opn(f): front(); do("open", f"--es f {f}"); return opened()
d = f"/sdcard/Android/data/{P}/files/"; E2 = "com.evil.demo"; uninstall(E2)
# two versions in the vault, one bundle
s, r = go("demo-1.0.apk"); check("1.0 is there", ver() == 1, r); s, r = go("demo-2.0.xapk"); check("2.0 over it, 1.0 kept", ver() == 2 and D + ":1" in r, r); opn("demo-2.0.xapk"); time.sleep(1); shot("diff-same")
opn("demo-1.0.apk"); time.sleep(1.5); shot("diff-old"); do("remove", f"--es pkg {D}", "--es w NORMAL"); tap("OK", "Uninstall", pkg="packageinstaller"); time.sleep(3); v = vwork(); check("both versions kept, with checksums", D + ":1:1" in v and re.search(D + r":2:[2-9]", v), v)
do("vcheck"); v = vwork(); check("vault is fine", "exactly as" in v and "bad=[]" in v, v); do("mkmove", "--es f move.zip --ez all true"); v = vwork(); check("bundle made", "Packed 2" in v, v)
z = subprocess.run(["adb", "-s", S, "exec-out", "cat", d + "move.zip"], capture_output=True).stdout; zf = zipfile.ZipFile(io.BytesIO(z)); print("     ", [(i.filename[-40:], i.file_size) for i in zf.infolist()][:5]); check("readable on a computer", zf.testzip() is None and zf.namelist()[0] == "list.json" and any(n.endswith("base.apk") for n in zf.namelist()))
do("oldmeta"); time.sleep(1.5); v = vwork(); check("apps kept by 0.10: no checksums yet", D + ":1:0" in v, v); do("vcheck"); v = vwork(); check("old ones are checked by signature", "exactly as" in v, v); do("mkmove", "--es f move.zip --ez all true"); v = vwork(); check("bundle from old ones", "Packed 2" in v, v)
# a new phone: empty vault
do("hurt", f"--es pkg {D} --ei code 1"); s, r = go("demo-1.0.apk"); do("remove", f"--es pkg {D}", "--es w NORMAL"); tap("OK", "Uninstall", pkg="packageinstaller"); time.sleep(3); do("vcheck"); v = vwork(); check("a damaged copy is replaced when the app is kept again", "exactly as" in v and D + ":1:1" in v, v)
do("vdel"); time.sleep(1.5); v = vwork(); check("vault empty", "items=[]" in v, v); do("openmove", "--es f move.zip"); v = vwork(); check("bundle opened", "Put 2" in v and D + ":1:1" in v and "Moving bundle" in v, v); do("ui", "--es tab vault"); time.sleep(1); shot("vault-opened"); do("openmove", "--es f move.zip"); v = vwork(); check("opened twice: nothing new", "Nothing new" in v and "2 were already there" in v, v)
front(); do("kept", f"--es pkg {D} --ei code 2"); opened(); do("go"); confirm(); r = finish(); check("installs from the moved vault", "DONE" in r and ver() == 2, r); x = run(); check("and runs", "v=2.0/2" in x, x)
# a bundle somebody changed
def redo(name, edit):
    o = io.BytesIO(); w = zipfile.ZipFile(o, "w")
    for i in zf.infolist():
        e = edit(i.filename, zf.read(i))
        if e: w.writestr(*e)
    w.close(); t = os.path.join(out, name); open(t, "wb").write(o.getvalue()); adb("push", t, d + name); os.remove(t)
import json, hashlib
other = open(os.path.join(demo, "demo-2.0-other.apk"), "rb").read(); L = json.loads(zf.read("list.json")); two = next(a for a in L["apps"] if a["code"] == 2); L["apps"] = [two]; h = hashlib.sha256(other).hexdigest(); old = two["id"]; two["id"] = "2-" + h[:10]; two["files"] = [{"name": "base.apk", "size": len(other), "sha256": h}]; L["sets"] = []
redo("fake.zip", lambda n, b: (n, json.dumps(L)) if n == "list.json" else (n.replace(old, two["id"]), other) if old in n and n.endswith("base.apk") else None); do("vdel"); time.sleep(1.5); do("openmove", "--es f fake.zip"); v = vwork(); check("another signer than the list says is refused", "signer differs" in v and "items=[]" in v, v)
redo("hurt.zip", lambda n, b: (n, b[:-9] + b"123456789") if n.endswith("/base.apk") and "/1-" in n else (n, b)); do("openmove", "--es f hurt.zip"); v = vwork(); check("one damaged app, the other goes in", "checksum differs" in v and D + ":2" in v and D + ":1" not in v, v); do("openmove", "--es f demo-1.0.apk"); v = vwork(); check("something else is no bundle", "Not a JustInstallrn moving bundle" in v, v)
s = opn("move.zip"); check("picked as an app file: says where to open it", "moving bundle" in s, s); do("ui", "--es lang en --es tab install")
# damage in the vault is found
do("vdel"); time.sleep(1); do("openmove", "--es f move.zip"); vwork(); do("hurt", f"--es pkg {D} --ei code 1"); do("vcheck"); v = vwork(); check("damage found", "1 of 2 are damaged" in v, v); do("ui", "--es tab vault"); time.sleep(1); shot("vault-damaged"); do("mkmove", "--es f bad.zip --ez all true"); v = vwork(); print("     bundle from a damaged vault:", v[:200])
# signer seen before, and a look-alike
uninstall(); opn("demo-2.0-other.apk"); h = hints(); check("another signer than before", "someone else than the same app you had" in h, h); opn("demo-1.0.apk"); h = hints(); check("the same signer: no hint", "hints=[]" in h, h)
lb = re.search(r"\|(.*?)\|", "||"); opn("demo-1.0.apk"); n = [x[0] for x in nodes() if x[0]]; name = next((x for x in n if x and x not in ("Back",)), "Demo"); do("plan", f"--es pkg {E2} --es label '{name}'"); do("go"); confirm(); r = finish(90); check("a look-alike is installed", ver(E2) == 99, r); opn("demo-1.0.apk"); h = hints(); check("look-alike is named", "same name as the installed" in h and E2 in h, (name, h)); time.sleep(.8); shot("twin"); uninstall(E2)
# the new app doesn't install after the old one was removed: the old one comes back
s, r = go("demo-2.0.apk"); check("2.0 again", ver() == 2, r); b = bytearray(open(os.path.join(demo, "demo-2.0-other.apk"), "rb").read()); k = b.index(b"classes.dex") + 200; b[k:k+64] = bytes(x ^ 255 for x in b[k:k+64]); t = os.path.join(out, "x.apk"); open(t, "wb").write(b); adb("push", t, d + "demo-bad.apk"); os.remove(t)
opn("demo-bad.apk"); do("opts", "--ez fresh true"); do("go"); tap("OK", "Uninstall", pkg="packageinstaller"); time.sleep(1.5); confirm(); time.sleep(2); confirm(); r = finish(90); check("old app put back", "FAIL" in r and "installed again" in r and ver() == 2, r); x = run(); check("and it runs", "v=2.0/2" in x, x)
# Stop also works while Android has not answered
uninstall(); opn("demo-1.0.apk"); do("go"); time.sleep(3); do("stop"); r = finish(10); n = sum("installerPackageName=" + P in x for x in sh("dumpsys package installs | sed '/Historical/,$d'").splitlines()); check("Stop ends the waiting at once", "FAIL" in r and ver() == 0 and n == 0, (n, r)); sh("input keyevent BACK"); s, r = go("demo-2.0.apk"); check("and the next install works", "DONE" in r and ver() == 2, r)
# pictures
for lang in ("ko", "en"):
    for th in ("light", "dark"):
        do("ui", f"--es lang {lang} --es theme {th} --es tab vault"); time.sleep(1); shot(f"vault-{lang}-{th}"); opn("demo-1.0.apk"); time.sleep(1.2); shot(f"pack-{lang}-{th}"); sh("input swipe 500 1700 500 500 300"); time.sleep(.8); shot(f"pack2-{lang}-{th}")
do("vdel"); time.sleep(1); uninstall(); print("bad", bad); sys.exit(bad > 0)
