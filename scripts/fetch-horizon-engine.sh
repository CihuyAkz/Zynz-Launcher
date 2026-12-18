#!/usr/bin/env bash
# Memasang mesin Rust (Starling v0.9.3) ke pohon kerja dari Release repo ini:
#   ZalithLauncher/src/main/jniLibs/arm64-v8a/*.so      pustaka mesin dan pendampingnya
#   ZalithLauncher/src/starling/{java,res,assets}       kelas Java, resource, dan aset (satu commit dengan pustaka)
#   ZalithLauncher/src/main/assets/licenses/rust-engine/ lisensi MIT sumber
# Semuanya ada di .gitignore dan tidak pernah disimpan ke repo. Dipanggil otomatis oleh Gradle (fetchHorizonEngine).
#
# OPSIONAL dan tidak pernah menggagalkan build: tanpa Release-nya, tanpa jaringan, atau dengan HORIZON_ENGINE=off,
# skrip hanya memberi tahu alasannya lalu keluar, dan APK dibangun tanpa mesin Rust.
#
# Pemakaian:
#   scripts/fetch-horizon-engine.sh                   ambil dari Release dan pasang
#   scripts/fetch-horizon-engine.sh --force           pasang ulang walau sudah terpasang
#   scripts/fetch-horizon-engine.sh --bundle BERKAS   pasang dari paket zip yang ada di komputer
#   scripts/fetch-horizon-engine.sh --remove          hapus berkas mesin yang pernah dipasang
#
# Paket yang diunduh dianggap data tak tepercaya: tanpa SHA-256 dan commit yang cocok tidak ada yang dipasang.

set -uo pipefail

ROOT="$(cd "$(dirname "${BASH_SOURCE[0]}")/.." && pwd)"
MODULE="$ROOT/ZalithLauncher"
MAIN="$MODULE/src/main"
ENGINE_DIR="$MODULE/src/starling"
JNI_DIR="$MAIN/jniLibs/arm64-v8a"
LICENSE_DIR="$MAIN/assets/licenses/rust-engine"
STAMP="$ROOT/.horizon-engine-installed"
CONFIG="$ROOT/horizon-engine.properties"
BUNDLE_NAME="rust-engine-arm64-v8a.zip"
MAX_BYTES=$((700 * 1024 * 1024))

say() { echo "Mesin Rust: $*"; }
skip() { say "$* Build berjalan tanpa mesin Rust."; exit 0; }

prop() {
  [ -f "$CONFIG" ] || return 0
  { tr -d '\r' < "$CONFIG" | grep -E "^[[:space:]]*$1[[:space:]]*=" || true; } \
    | tail -n 1 | sed -E 's/^[^=]*=[[:space:]]*//; s/[[:space:]]+$//'
}
manifest() { tr -d '\r' < "$2" | awk -v k="$1" 'index($0, k "=") == 1 { v = substr($0, length(k) + 2) } END { if (v != "") print v }'; }
sha256_of() { if command -v sha256sum > /dev/null 2>&1; then sha256sum "$1" | cut -d' ' -f1; else shasum -a 256 "$1" | cut -d' ' -f1; fi; }

# Hanya berkas yang dipasang skrip ini (dicatat di $LIBLIST) yang dihapus: pustaka lain di jniLibs milik Zalith/Zynz tidak disentuh.
LIBLIST="$ROOT/.horizon-engine-libs"
remove_engine() {
  if [ -f "$LIBLIST" ]; then
    while IFS= read -r name; do
      case "$name" in */* | "" | .*) continue ;; esac
      rm -f "$JNI_DIR/$name"
    done < "$LIBLIST"
  fi
  rm -rf "$ENGINE_DIR" "$LICENSE_DIR"
  rm -f "$STAMP" "$LIBLIST"
}

FORCE=0; REMOVE=0; BUNDLE_LOCAL=""
while [ $# -gt 0 ]; do
  case "$1" in
    --force) FORCE=1; shift ;;
    --remove) REMOVE=1; shift ;;
    --bundle) [ $# -ge 2 ] || { echo "--bundle butuh jalur berkas." >&2; exit 1; }; BUNDLE_LOCAL="$2"; shift 2 ;;
    -h | --help) awk 'NR > 1 && /^#/ { sub(/^# ?/, ""); print; next } NR > 1 { exit }' "$0"; exit 0 ;;
    *) echo "Argumen tidak dikenal: $1" >&2; exit 1 ;;
  esac
done

if [ "$REMOVE" = 1 ]; then remove_engine; say "berkas mesin dihapus."; exit 0; fi
[ "${HORIZON_ENGINE:-}" = "off" ] && skip "Dilewati (HORIZON_ENGINE=off)."
[ -f "$CONFIG" ] || skip "horizon-engine.properties tidak ada."
for tool in unzip curl; do command -v "$tool" > /dev/null 2>&1 || skip "'$tool' tidak ada."; done

REPO="${HORIZON_ENGINE_RELEASE_REPO:-$(prop release_repo)}"
COMMIT="$(prop commit)"
TAG="$(bash "$ROOT/scripts/build-horizon-engine.sh" --print-tag 2> /dev/null)" || skip "Tanda Release tidak bisa dihitung."
[ -n "$REPO" ] || skip "release_repo kosong."

if [ "$FORCE" = 0 ] && [ -z "$BUNDLE_LOCAL" ] && [ -f "$STAMP" ] && [ "$(cat "$STAMP")" = "$TAG" ] && [ -f "$JNI_DIR/libsunrise_android.so" ]; then
  say "sudah terpasang ($TAG)."
  exit 0
fi

WORK="$(mktemp -d)"
trap 'rm -rf "$WORK"' EXIT
if [ -n "$BUNDLE_LOCAL" ]; then
  [ -f "$BUNDLE_LOCAL" ] || { echo "Mesin Rust: $BUNDLE_LOCAL tidak ditemukan." >&2; exit 1; }
  cp "$BUNDLE_LOCAL" "$WORK/$BUNDLE_NAME"
else
  BASE="https://github.com/$REPO/releases/download/$TAG"
  say "mengunduh $TAG dari $REPO ..."
  if ! curl -fsSL --retry 3 --max-time 900 -o "$WORK/$BUNDLE_NAME" "$BASE/$BUNDLE_NAME"; then
    skip "Release $TAG belum ada di $REPO (jalankan workflow \"Bangun mesin Rust (Horizon)\" dulu)."
  fi
  curl -fsSL --retry 3 --max-time 60 -o "$WORK/$BUNDLE_NAME.sha256" "$BASE/$BUNDLE_NAME.sha256" \
    || skip "SHA-256 paket tidak bisa diunduh, paket tidak dipasang."
  EXPECT="$(cut -d' ' -f1 < "$WORK/$BUNDLE_NAME.sha256")"
  [ "$(sha256_of "$WORK/$BUNDLE_NAME")" = "$EXPECT" ] || { echo "Mesin Rust: SHA-256 paket tidak cocok, tidak dipasang." >&2; exit 3; }
fi
[ "$(wc -c < "$WORK/$BUNDLE_NAME" | tr -d ' ')" -le "$MAX_BYTES" ] || { echo "Mesin Rust: paket terlalu besar." >&2; exit 4; }

# Hanya entri bernama pasti yang dibaca; tidak ada yang dijalankan dari paket.
unzip -q -o "$WORK/$BUNDLE_NAME" -d "$WORK/bundle" || { echo "Mesin Rust: paket rusak." >&2; exit 4; }
PROPS="$WORK/bundle/engine.properties"
[ -f "$PROPS" ] || { echo "Mesin Rust: engine.properties tidak ada di paket." >&2; exit 4; }
[ "$(manifest commit "$PROPS")" = "$COMMIT" ] || { echo "Mesin Rust: commit paket tidak sama dengan yang dipatok." >&2; exit 4; }
[ "$(manifest abi "$PROPS")" = "arm64-v8a" ] || { echo "Mesin Rust: ABI paket bukan arm64-v8a." >&2; exit 4; }
for lib in "$WORK"/bundle/jniLibs/arm64-v8a/*.so; do
  name="$(basename "$lib")"
  want="$(manifest "sha256.$name" "$PROPS")"
  [ -n "$want" ] && [ "$(sha256_of "$lib")" = "$want" ] || { echo "Mesin Rust: SHA-256 $name tidak cocok." >&2; exit 3; }
done
[ -f "$WORK/bundle/jniLibs/arm64-v8a/libsunrise_android.so" ] || { echo "Mesin Rust: libsunrise_android.so tidak ada." >&2; exit 4; }

remove_engine
mkdir -p "$ENGINE_DIR" "$LICENSE_DIR"
# Pustaka yang namanya sudah ada di jniLibs (milik repo, mis. libc++_shared.so) tidak ditimpa.
: > "$LIBLIST"
for lib in "$WORK"/bundle/jniLibs/arm64-v8a/*.so; do
  name="$(basename "$lib")"
  if [ -e "$JNI_DIR/$name" ]; then
    say "$name sudah ada di jniLibs (milik repo), tidak ditimpa."
    continue
  fi
  cp "$lib" "$JNI_DIR/$name"
  echo "$name" >> "$LIBLIST"
done
cp -r "$WORK/bundle/java" "$ENGINE_DIR/java"
cp -r "$WORK/bundle/res" "$ENGINE_DIR/res"
[ -d "$WORK/bundle/assets" ] && cp -r "$WORK/bundle/assets" "$ENGINE_DIR/assets"
[ -d "$WORK/bundle/licenses" ] && cp -r "$WORK/bundle/licenses/." "$LICENSE_DIR/"
printf '%s' "$TAG" > "$STAMP"
say "terpasang ($TAG): $(wc -l < "$LIBLIST" | tr -d ' ') pustaka, $(find "$ENGINE_DIR/java" -name '*.java' | wc -l | tr -d ' ') kelas Java."
exit 0
