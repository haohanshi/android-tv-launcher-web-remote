#!/usr/bin/env bash
# Build from the checked-in sources. No network, deployment, or key generation.
set -euo pipefail
cd "$(dirname "$0")/.."
root=$PWD
if [[ -n ${JAVA_HOME:-} ]]; then export PATH="$JAVA_HOME/bin:$PATH"; fi
sdk=${ANDROID_HOME:-${ANDROID_SDK_ROOT:-}}
tools=${BUILD_TOOLS_DIR:-"$sdk/build-tools/35.0.0"}
platform=${ANDROID_JAR:-"$sdk/platforms/android-35/android.jar"}
output=${OUTPUT_DIR:-"$root/build"}
[[ -f $platform && -x $tools/d8 ]] || { echo 'Set ANDROID_HOME or ANDROID_JAR and BUILD_TOOLS_DIR. See README.md.' >&2; exit 1; }
mkdir -p "$output"
tmp=$(mktemp -d "$output/tmp.XXXXXXXX")
trap 'rm -rf -- "$tmp"' EXIT
build_app() {
  local module=$1 name=$2 key=$3 passfile=$4
  local dir="$tmp/$module"
  local assets=()
  mkdir -p "$dir/classes" "$dir/dex"
  javac --release 8 -classpath "$platform" -d "$dir/classes" "$module"/*.java
  "$tools/d8" --lib "$platform" --min-api 26 --output "$dir/dex" "$dir"/classes/local/qing/*/*.class
  if [[ -d $module/assets ]]; then assets=(-A "$module/assets"); fi
  if [[ -d $module/res ]]; then
    "$tools/aapt2" compile --dir "$module/res" -o "$dir/res.zip"
    assets+=("$dir/res.zip")
  fi
  "$tools/aapt2" link ${assets[@]+"${assets[@]}"} -I "$platform" --manifest "$module/AndroidManifest.xml" -o "$dir/base.zip"
  (cd "$dir/dex" && zip -q ../base.zip classes.dex)
  "$tools/zipalign" -f 4 "$dir/base.zip" "$dir/unsigned.apk"
  if [[ -n $key || -n $passfile ]]; then
    [[ -f $key && -f $passfile ]] || { echo "Missing signing files for $module" >&2; exit 1; }
    "$tools/apksigner" sign --ks "$key" --ks-pass "file:$passfile" --out "$dir/signed.apk" "$dir/unsigned.apk"
    "$tools/apksigner" verify "$dir/signed.apk"
    cp "$dir/signed.apk" "$output/$name.apk"
    echo "Verified $output/$name.apk"
  else
    cp "$dir/unsigned.apk" "$output/$name-unsigned.apk"
    echo "Built $output/$name-unsigned.apk"
  fi
}
build_app launcher SlateHome "${HOME_KEYSTORE:-}" "${HOME_PASS_FILE:-}"
build_app shortcut SlateRemote "${REMOTE_KEYSTORE:-}" "${REMOTE_PASS_FILE:-}"
