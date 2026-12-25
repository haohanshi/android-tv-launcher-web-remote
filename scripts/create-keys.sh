#!/usr/bin/env bash
set -euo pipefail
umask 077
if [[ -n ${JAVA_HOME:-} ]]; then export PATH="$JAVA_HOME/bin:$PATH"; fi
command -v keytool >/dev/null
command -v openssl >/dev/null
root=$(cd "$(dirname "$0")/.." && pwd -P)
dest=${1:-}
if [[ $dest != /* || -e $dest || -L $dest ]]; then
  echo 'Choose a new absolute directory outside the repository.' >&2
  exit 1
fi
parent=$(cd "$(dirname "$dest")" && pwd -P)
case "$parent/" in "$root/"*) echo 'Keys must stay outside the repository.' >&2; exit 1;; esac
mkdir -m 700 "$dest"
for alias in home remote; do
  openssl rand -hex 32 > "$dest/$alias.pass"
  keytool -genkeypair -keystore "$dest/$alias.p12" -storetype PKCS12 \
    -storepass:file "$dest/$alias.pass" -alias "$alias" -keyalg RSA \
    -keysize 3072 -validity 10000 -dname "CN=Slate TV $alias"
done
echo 'Two private signing identities created. Back up both keys and password files securely.'
