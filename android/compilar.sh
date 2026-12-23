#!/bin/sh
# Gera ../LinhaDeFogo.apk. Precisa: aapt, dalvik-exchange, zipalign, apksigner, android-sdk-platform-23 e um JDK.
# Uso: CHAVE=/caminho/chave.jks SENHA=... ./compilar.sh
set -e
cd "$(dirname "$0")"
SDK=/usr/lib/android-sdk/platforms/android-23/android.jar
T=$(mktemp -d)
mkdir -p "$T/assets" "$T/classes"
cp ../index.html "$T/assets/"
javac --release 8 -classpath "$SDK" -d "$T/classes" src/com/n1kvamw/linhadefogo/*.java
dalvik-exchange --dex --output="$T/classes.dex" "$T/classes"
aapt package -f -M AndroidManifest.xml -S res -A "$T/assets" -I "$SDK" -F "$T/base.apk"
(cd "$T" && aapt add base.apk classes.dex >/dev/null)
zipalign -f 4 "$T/base.apk" "$T/alinhado.apk"
apksigner sign --ks "$CHAVE" --ks-pass "pass:$SENHA" --out ../LinhaDeFogo.apk "$T/alinhado.apk"
rm -f ../LinhaDeFogo.apk.idsig
rm -rf "$T"
