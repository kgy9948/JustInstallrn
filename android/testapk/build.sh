#!/bin/bash
# 시험용 앱 만들기:  bash build.sh <나올 폴더>   (두 버전 · 두 서명 · 나뉜 조각 · 시험용 표시 · 옛 대상). 단위 시험 자료는 app/src/test/resources 에 둠
set -e; P=:; [ "$OS" = Windows_NT ] && P=";"; cd "$(dirname "$0")"; O=$(cd "$(mkdir -p "$1"; echo "$1")" && pwd); S=${ANDROID_HOME:-$LOCALAPPDATA/Android/Sdk}; S=$(cygpath -u "$S"); B=$S/build-tools/35.0.0; J=$S/platforms/android-35/android.jar; JB=$(cygpath -u "${JAVA_HOME:?}")/bin
W=$(cygpath -m "$O")/w; rm -rf "$W"; mkdir -p "$W/c"; Jw=$(cygpath -m "$J")
for k in a b; do [ -f "$O/$k.p12" ] || "$JB/keytool" -genkeypair -keystore "$W/../$k.p12" -storetype PKCS12 -alias $k -keyalg RSA -keysize 2048 -validity 9999 -dname "CN=Demo signer $k" -storepass demodemo >/dev/null 2>&1; done
"$B/aapt2" compile --dir res -o "$W/res.zip"
link() { # 이름 코드 버전 대상 추가속성 나머지…
  sed "s|@EXTRA@|$5|" AndroidManifest.xml > "$W/m_$1.xml"; "$B/aapt2" link -I "$Jw" --manifest "$W/m_$1.xml" --java "$W/gen" --min-sdk-version 26 --target-sdk-version $4 --version-code $2 --version-name $3 -o "$W/$1.apk" "${@:6}" "$W/res.zip"; }
link gen 1 1.0 35 ""; "$JB/javac" -nowarn --release 17 -cp "$Jw" -d "$W/c" $(find src "$W/gen" -name '*.java') 2>/dev/null
"$B/d8.bat" --lib "$Jw" --min-api 26 --output "$W" $(find "$W/c" -name '*.class')
put() { python - "$@" <<'P'
import sys,zipfile
a,*l=sys.argv[1:]
with zipfile.ZipFile(a,'a') as z:
    for x in l:
        n,f=x.split('=',1); i=zipfile.ZipInfo(n,(2020,1,1,0,0,0)); i.compress_type=zipfile.ZIP_STORED if n.endswith('.so') else zipfile.ZIP_DEFLATED; z.writestr(i,open(f,'rb').read())
P
}
fin() { "$B/zipalign" -f -P 16 4 "$1" "$2"; "$B/apksigner.bat" sign --ks "$W/../$3.p12" --ks-pass pass:demodemo --min-sdk-version 26 "$2"; rm -f "$2.idsig"; }
python -c "open(r'$W/lib.so','wb').write(b'\x7fELF'+bytes(5000))"
one() { link "$@"; put "$W/$1.apk" classes.dex="$W/classes.dex" lib/arm64-v8a/libdemo.so="$W/lib.so" lib/x86_64/libdemo.so="$W/lib.so"; }
one v1 1 1.0 35 ""; fin "$W/v1.apk" "$O/demo-1.0.apk" a
one v2 2 2.0 35 ""; fin "$W/v2.apk" "$O/demo-2.0.apk" a; fin "$W/v2.apk" "$O/demo-2.0-other.apk" b
one test 3 3.0 35 'android:testOnly="true"'; fin "$W/test.apk" "$O/demo-test.apk" a
one old 3 3.0 21 ""; fin "$W/old.apk" "$O/demo-old.apk" a
link sp 2 2.0 35 "" --split "$W/s_ko.apk${P}ko" --split "$W/s_fr.apk${P}fr" --split "$W/s_hdpi.apk${P}hdpi" --split "$W/s_xxhdpi.apk${P}xxhdpi"; put "$W/sp.apk" classes.dex="$W/classes.dex"; mkdir -p "$W/sp"; fin "$W/sp.apk" "$W/sp/base.apk" a
for s in ko fr hdpi xxhdpi; do fin "$W/s_$s.apk" "$W/sp/split_config.$s.apk" a; done
for x in arm64_v8a:arm64-v8a x86_64:x86_64; do IFS=: read n d <<< "$x"
  echo "<manifest xmlns:android=\"http://schemas.android.com/apk/res/android\" package=\"com.namulabs.demo\" split=\"config.$n\" android:versionCode=\"2\"><application android:hasCode=\"false\" android:extractNativeLibs=\"false\"/></manifest>" > "$W/abi.xml"
  "$B/aapt2" link -I "$Jw" --manifest "$W/abi.xml" --min-sdk-version 26 -o "$W/abi_$n.apk"; put "$W/abi_$n.apk" lib/$d/libdemo.so="$W/lib.so"; fin "$W/abi_$n.apk" "$W/sp/split_config.$n.apk" a; done
python - "$W/sp" "$(cygpath -m "$O")" <<'P'
import sys,zipfile,os,json
s,o=sys.argv[1:]; l=sorted(f for f in os.listdir(s) if f.endswith('.apk'))
with zipfile.ZipFile(o+'/demo-2.0.apks','w') as z:
    for f in l: z.write(s+'/'+f,f)
with zipfile.ZipFile(o+'/demo-2.0.xapk','w') as z:
    for f in l: z.write(s+'/'+f,f)
    z.writestr('manifest.json',json.dumps({'package_name':'com.namulabs.demo','version_code':'2'})); z.writestr('Android/obb/com.namulabs.demo/main.2.com.namulabs.demo.obb',b'obb data')
P
rm -rf "$W"; ls -l "$O" | awk '{print $5,$9}'
