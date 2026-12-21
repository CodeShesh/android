#!/usr/bin/env bash
set -euo pipefail

if [[ $# -ne 4 ]]; then
  echo "Usage: sign-release.sh UNSIGNED_DIR OUT_DIR VERSION BUILD_TOOLS_DIR" >&2
  exit 2
fi

unsigned_dir=$1
out_dir=$2
version=$3
build_tools=$4
upload_alias=upload
app_signing_alias=app-signing

for name in ANDROID_UPLOAD_KEYSTORE ANDROID_UPLOAD_KEYSTORE_PASSWORD ANDROID_UPLOAD_CERT_SHA256 \
  ANDROID_APP_SIGNING_KEYSTORE ANDROID_APP_SIGNING_KEYSTORE_PASSWORD ANDROID_APP_SIGNING_CERT_SHA256; do
  if [[ -z ${!name:-} ]]; then
    echo "$name is not set." >&2
    exit 1
  fi
done

umask 077
work=$(mktemp -d)
trap 'rm -rf "$work"' EXIT

fail() {
  echo "$1" >&2
  exit 1
}

normalized() {
  tr -d ': \r\n' | tr '[:lower:]' '[:upper:]'
}

printf '%s' "$ANDROID_UPLOAD_KEYSTORE" | base64 --decode > "$work/upload.p12" 2>/dev/null ||
  fail "ANDROID_UPLOAD_KEYSTORE is not valid base64."
printf '%s' "$ANDROID_APP_SIGNING_KEYSTORE" | base64 --decode > "$work/app-signing.p12" 2>/dev/null ||
  fail "ANDROID_APP_SIGNING_KEYSTORE is not valid base64."

mkdir -p "$out_dir"
aab="$out_dir/code-shesh-$version.aab"
apk="$out_dir/code-shesh-$version.apk"
cp "$unsigned_dir/app-release.aab" "$aab"

jarsigner -keystore "$work/upload.p12" -storetype PKCS12 -storepass:env ANDROID_UPLOAD_KEYSTORE_PASSWORD \
  -sigalg SHA256withRSA -digestalg SHA-256 "$aab" "$upload_alias" > "$work/jarsigner-sign.log" 2>&1 ||
  fail "jarsigner could not sign the bundle with the upload key. Check ANDROID_UPLOAD_KEYSTORE and its password."
jarsigner -verify -strict -keystore "$work/upload.p12" -storetype PKCS12 -storepass:env ANDROID_UPLOAD_KEYSTORE_PASSWORD \
  "$aab" "$upload_alias" > "$work/jarsigner-verify.log" 2>&1 || {
  cat "$work/jarsigner-verify.log" >&2
  fail "The signed bundle did not verify."
}
bundle_signer=$(keytool -printcert -jarfile "$aab" | sed -n 's/^[[:space:]]*SHA256:[[:space:]]*//p' | sed -n 1p | normalized)
[[ $bundle_signer == $(printf '%s' "$ANDROID_UPLOAD_CERT_SHA256" | normalized) ]] ||
  fail "The bundle's signer is $bundle_signer, not the upload certificate in ANDROID_UPLOAD_CERT_SHA256. Check that the keystore secrets are not swapped."

"$build_tools/zipalign" -c -P 16 -v 4 "$unsigned_dir/app-release-unsigned.apk" > "$work/zipalign.log" 2>&1 || {
  tail -n 20 "$work/zipalign.log" >&2
  fail "The unsigned APK is not aligned."
}
"$build_tools/apksigner" sign --ks "$work/app-signing.p12" --ks-type PKCS12 --ks-key-alias "$app_signing_alias" \
  --ks-pass env:ANDROID_APP_SIGNING_KEYSTORE_PASSWORD --key-pass env:ANDROID_APP_SIGNING_KEYSTORE_PASSWORD \
  --v4-signing-enabled false --in "$unsigned_dir/app-release-unsigned.apk" --out "$apk" > "$work/apksigner-sign.log" 2>&1 ||
  fail "apksigner could not sign the APK with the app signing key. Check ANDROID_APP_SIGNING_KEYSTORE and its password."
"$build_tools/apksigner" verify --verbose --print-certs "$apk" > "$work/apksigner-verify.log" 2>&1 || {
  cat "$work/apksigner-verify.log" >&2
  fail "The signed APK did not verify."
}
grep -q '^Verified using v3 scheme (APK Signature Scheme v3): true' "$work/apksigner-verify.log" ||
  fail "The signed APK is not verified with the v3 scheme."
apk_signer=$(sed -n 's/^Signer #1 certificate SHA-256 digest: //p' "$work/apksigner-verify.log" | normalized)
[[ $apk_signer == $(printf '%s' "$ANDROID_APP_SIGNING_CERT_SHA256" | normalized) ]] ||
  fail "The APK's signer is $apk_signer, not the app signing certificate in ANDROID_APP_SIGNING_CERT_SHA256. Check that the keystore secrets are not swapped."
[[ $(grep -c '^Signer #[0-9]* certificate SHA-256 digest:' "$work/apksigner-verify.log") -eq 1 ]] ||
  fail "The APK has more than one signer."

echo "Bundle signed by the upload certificate $bundle_signer"
echo "APK signed by the app signing certificate $apk_signer"
