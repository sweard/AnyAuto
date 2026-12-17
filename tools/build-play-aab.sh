#!/usr/bin/env bash
# Build the com.zole.anyauto Play bundle or GitHub APK from the selected AnyAuto commit.
set -euo pipefail

channel=PLAY
if [[ ${1:-} == --github-apk ]]; then
    channel=GITHUB
    shift
fi
if [[ $# != 3 && $# != 4 ]]; then
    printf 'Usage: bash %s <AnyAuto repo> <signing-key.json> <output.aab>\n' "$0" >&2
    printf '       bash %s <AnyAuto repo> <upload.p12> [password file] <output.aab>\n' "$0" >&2
    printf '       bash %s --github-apk <AnyAuto repo> <signing-key.json> <output.apk>\n' "$0" >&2
    exit 2
fi

: "${ANDROID_HOME:?Set ANDROID_HOME to the Android SDK directory}"
: "${JAVA_HOME:?Set JAVA_HOME to the JDK 21 directory}"
export ANDROID_HOME JAVA_HOME
export PATH="$JAVA_HOME/bin:$PATH"

absolute_path() {
    python3 -c 'from pathlib import Path; import sys; print(Path(sys.argv[1]).resolve())' "$1"
}

repo=$(absolute_path "$1")
keystore=$(absolute_path "$2")
output=$(absolute_path "${!#}")
package=com.zole.anyauto
if [[ "$channel" == GITHUB && ( "$keystore" != *.json || "$output" != *.apk ) ]]; then
    echo 'GitHub APKs require the NS1 signing JSON and an .apk output path.' >&2
    exit 2
elif [[ "$channel" == PLAY && "$output" != *.aab ]]; then
    echo 'Play bundles require an .aab output path.' >&2
    exit 2
fi
upload_fingerprint=6169ac146844ffe09c685cfb19dad57dadaddb69068f363ab190f677c26a91a0
ns1_upload_fingerprint=83719c740a0a4ae6377ddb33cbadce27c807695524dbf08202717d72c4628061
sign_args=(-keystore "$keystore" -storetype PKCS12)

if [[ ! -r "$keystore" || -e "$output" ]]; then
    printf 'Provide a readable keystore and an output path that does not exist.\n' >&2
    exit 1
fi
if [[ "$keystore" == *.json ]]; then
    if [[ $# != 3 ]]; then
        printf 'A JSON signing key takes no password file.\n' >&2
        exit 1
    fi
elif [[ $# == 4 ]]; then
    password_file=$(absolute_path "$3")
    if [[ ! -r "$password_file" ]]; then
        printf 'Provide a readable password file.\n' >&2
        exit 1
    fi
    sign_args+=(-storepass:file "$password_file")
elif [[ ! -t 0 ]]; then
    printf 'Run in a terminal to enter the keystore password, or provide a password file.\n' >&2
    exit 1
fi
if [[ ! -r "$ANDROID_HOME/platforms/android-36/android.jar" ||
      ! -x "$ANDROID_HOME/build-tools/36.0.0/aapt2" ]]; then
    printf 'Install Android SDK Platform 36 and Build-Tools 36.0.0.\n' >&2
    exit 1
fi

case $(uname -s) in
    Darwin) aapt_platform=osx ;;
    Linux) aapt_platform=linux ;;
    *) printf 'Use macOS or Linux to run the AnyAuto build tools.\n' >&2; exit 1 ;;
esac

work=$(mktemp -d /tmp/anyauto-play-aab.XXXXXX)
trap 'rm -rf -- "$work"' EXIT
git -C "$repo" archive HEAD | tar -xf - -C "$work"
cd "$work"

if [[ "$channel" == PLAY ]]; then
    aapt_version=9.4.1-15978811
    bundletool_version=1.18.3
    curl -fsSL --retry 2 --max-time 90 \
        "https://dl.google.com/dl/android/maven2/com/android/tools/build/aapt2/$aapt_version/aapt2-$aapt_version-$aapt_platform.jar" \
        -o aapt2.jar
    unzip -oq aapt2.jar aapt2
    chmod u+x aapt2
    curl -fsSL --retry 2 --max-time 90 \
        "https://github.com/google/bundletool/releases/download/$bundletool_version/bundletool-all-$bundletool_version.jar" \
        -o bundletool.jar
fi

python3 - "$package" "$channel" <<'PY'
from pathlib import Path
import sys
import xml.etree.ElementTree as ET

package, channel = sys.argv[1:]
source = Path('src/com/mag/anyauto/UpdateChannel.java')
code = source.read_text()
marker = 'static final UpdateChannel CURRENT = LOCAL;'
if code.count(marker) != 1 or channel not in ('GITHUB', 'PLAY'):
    raise SystemExit('Unsupported update channel configuration')
source.write_text(code.replace(marker, f'static final UpdateChannel CURRENT = {channel};'))

build_file = Path('build.sh')
build = build_file.read_text()
for old, new in (
    ('BT=$SDK/build-tools/35.0.0', 'BT=$SDK/build-tools/36.0.0'),
    ('COMPILE_SDK=35', 'COMPILE_SDK=36'),
    ('APP_ID=com.mag.anyauto', f'APP_ID={package}'),
    ('TARGET_SDK=35', 'TARGET_SDK=36'),
    ('--java build/gen --extra-packages', '--java build/gen --custom-package com.mag.anyauto --extra-packages'),
):
    if build.count(old) != 1:
        raise SystemExit(f'Unsupported AnyAuto build layout: {old}')
    build = build.replace(old, new)
start = build.index('[ -f keys/anyauto.keystore ]')
end = build.index('rm -f $APK.idsig', start)
build_file.write_text(build[:start] + 'cp build/aligned.apk "$APK"\n' + build[end:])

manifest_file = Path('AndroidManifest.xml')
manifest = manifest_file.read_text()
for name in ('shizuku', 'files'):
    old = f'android:authorities="com.mag.anyauto.{name}"'
    if manifest.count(old) != 1:
        raise SystemExit(f'Unsupported AnyAuto provider layout: {old}')
    manifest = manifest.replace(old, f'android:authorities="{package}.{name}"')
if channel == 'PLAY':
    # Only the GitHub updater needs networking and a provider for downloaded APKs.
    android = 'http://schemas.android.com/apk/res/android'
    ET.register_namespace('android', android)
    root = ET.fromstring(manifest)
    app = root.find('application')
    for permission in root.findall('uses-permission'):
        if permission.get(f'{{{android}}}name') == 'android.permission.INTERNET':
            root.remove(permission)
    for provider in app.findall('provider'):
        if provider.get(f'{{{android}}}authorities') == f'{package}.files':
            app.remove(provider)
    manifest = ET.tostring(root, encoding='unicode')
manifest_file.write_text(manifest)
PY

sh ./build.sh
if [[ "$channel" == PLAY ]] && grep -Eq 'android\.permission\.INTERNET|com\.zole\.anyauto\.files' build/manifest.txt; then
    echo 'Unexpected APK updater permission or provider in Play build.' >&2
    exit 1
fi
bt="$ANDROID_HOME/build-tools/36.0.0"
if [[ "$channel" == GITHUB ]]; then
    grep -qF 'android.permission.INTERNET' build/manifest.txt
    grep -qF "$package.files" build/manifest.txt
    unsigned=build/aligned.apk
    signed=build/signed.apk
else
    unsigned=build/unsigned.aab
    signed=build/signed.aab
    ./aapt2 convert --output-format proto -o build/proto.apk build/base.apk
python3 - <<'PY'
from pathlib import Path
from zipfile import ZIP_DEFLATED, ZipFile

build = Path('build')
with ZipFile(build / 'proto.apk') as resources, ZipFile(build / 'base.zip', 'w', ZIP_DEFLATED) as module:
    module.writestr('manifest/AndroidManifest.xml', resources.read('AndroidManifest.xml'))
    module.writestr('resources.pb', resources.read('resources.pb'))
    for entry in resources.infolist():
        if not entry.is_dir() and entry.filename.startswith(('res/', 'assets/')):
            module.writestr(entry.filename, resources.read(entry))
    for dex in sorted((build / 'dex').glob('classes*.dex')):
        module.write(dex, f'dex/{dex.name}')
    java_resources = build / 'javares'
    for resource in sorted(java_resources.rglob('*')):
        if resource.is_file():
            module.write(resource, f'root/{resource.relative_to(java_resources)}')
PY

    java -jar bundletool.jar build-bundle --modules=build/base.zip --output="$unsigned"
fi

if [[ "$keystore" == *.json ]]; then
    cat > SignRelease.java <<'JAVA'
import com.android.apksig.ApkSigner;
import java.io.File;
import java.security.cert.X509Certificate;
import java.io.BufferedReader;
import java.io.ByteArrayInputStream;
import java.io.InputStreamReader;
import java.math.BigInteger;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.security.KeyFactory;
import java.security.cert.CertificateFactory;
import java.security.interfaces.RSAPublicKey;
import java.security.spec.RSAPrivateKeySpec;
import java.util.HexFormat;
import java.util.List;
import java.util.zip.ZipFile;
import jdk.security.jarsigner.JarSigner;

class SignRelease {
    public static void main(String[] args) throws Exception {
        var input = new BufferedReader(new InputStreamReader(System.in, StandardCharsets.US_ASCII));
        var modulus = new BigInteger(input.readLine());
        var publicExponent = new BigInteger(input.readLine());
        var privateExponent = new BigInteger(input.readLine());
        var certificateBytes = HexFormat.of().parseHex(input.readLine());
        var factory = CertificateFactory.getInstance("X.509");
        var certificate = factory.generateCertificate(new ByteArrayInputStream(certificateBytes));
        if (!(certificate.getPublicKey() instanceof RSAPublicKey publicKey)
                || !modulus.equals(publicKey.getModulus())
                || !publicExponent.equals(publicKey.getPublicExponent())) {
            throw new IllegalArgumentException("JSON RSA public parameters do not match its certificate");
        }

        var privateKey = KeyFactory.getInstance("RSA")
                .generatePrivate(new RSAPrivateKeySpec(modulus, privateExponent));
        if (args[0].endsWith(".apk")) {
            var config = new ApkSigner.SignerConfig.Builder("AnyAuto", privateKey,
                    List.of((X509Certificate) certificate)).build();
            new ApkSigner.Builder(List.of(config))
                    .setInputApk(new File(args[0])).setOutputApk(new File(args[1]))
                    .setDebuggableApkPermitted(false).setV4SigningEnabled(false).build().sign();
            return;
        }
        var certificatePath = factory.generateCertPath(List.of(certificate));
        var signer = new JarSigner.Builder(privateKey, certificatePath).signerName("UPLOAD").build();
        try (var bundle = new ZipFile(args[0]); var signedBundle = Files.newOutputStream(Path.of(args[1]))) {
            signer.sign(bundle, signedBundle);
        }
    }
}
JAVA
    # Pass key data by pipe so it never appears in arguments or a second file.
    python3 - "$keystore" <<'PY' | java -cp "$bt/lib/apksigner.jar" SignRelease.java "$unsigned" "$signed"
import json
from pathlib import Path
import re
import sys

try:
    key = json.loads(Path(sys.argv[1]).read_text(encoding='utf-8'))
    fields = [key[name] for name in ('n', 'e', 'd', 'cert')]
    if any(not isinstance(value, str) for value in fields):
        raise ValueError
    if any(not re.fullmatch(r'[0-9]+', value) for value in fields[:3]):
        raise ValueError
    if not re.fullmatch(r'(?:[0-9a-fA-F]{2})+', fields[3]):
        raise ValueError
except (OSError, ValueError, KeyError, TypeError):
    sys.exit('Expected a signing JSON with decimal n/e/d strings and a hexadecimal certificate.')

print(*fields, sep='\n')
PY
else
    jarsigner "${sign_args[@]}" -signedjar "$signed" "$unsigned" upload
fi

if [[ "$channel" == GITHUB ]]; then
    "$bt/apksigner" verify --print-certs "$signed" > build/apk-verification.txt
    grep -Fqx "Signer #1 certificate SHA-256 digest: $ns1_upload_fingerprint" build/apk-verification.txt
    "$bt/zipalign" -c 4 "$signed"
    "$bt/aapt2" dump badging "$signed" > build/apk-badging.txt
    grep -Fq "package: name='$package' " build/apk-badging.txt
else
    jarsigner -verify "$signed"
    key_fingerprint=$(keytool -J-Duser.language=en -J-Duser.country=US -printcert -jarfile "$signed" |
        awk '$1 == "SHA256:" { print $2 }' | tr -d ':' | tr '[:upper:]' '[:lower:]')
    if [[ "$keystore" == *.json ]]; then
        upload_fingerprint=$ns1_upload_fingerprint
    fi
    if [[ "$key_fingerprint" != "$upload_fingerprint" ]]; then
        printf 'Unexpected Play upload certificate.\n' >&2
        exit 1
    fi
    java -jar bundletool.jar validate --bundle="$signed" > build/bundle-validation.txt
    actual_package=$(java -jar bundletool.jar dump manifest --bundle="$signed" --xpath=/manifest/@package)
    [[ "$actual_package" == "$package" ]]
fi

mkdir -p "$(dirname "$output")"
(set -o noclobber; cat "$signed" > "$output")
printf 'Built %s\n' "$output"
