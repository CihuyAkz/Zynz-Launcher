#!/usr/bin/env bash
# Membangun mesin Rust (Starling v0.9.3) untuk Zynz Launcher dari SUMBER di GitHub Actions, lalu mengemasnya
# sebagai satu paket zip (pustaka .so, kelas Java, resource, dan aset) dan menerbitkannya sebagai Release.
# Build APK Zynz hanya mengambil paket itu (scripts/fetch-horizon-engine.sh).
#
# Dua mode sumber (horizon-engine.properties):
#   source_dir=engine/starling   SUMBER LOKAL (bawaan sekarang): pohon Starling yang sudah ada di repo ini dibangun apa adanya;
#                                tidak ada yang diambil dari GitHub dan tidak ada patch yang diterapkan lagi.
#   source_dir kosong            mode lama: ambil source_repo @ commit lalu terapkan third_party/horizon-patches/<patch_set>.
#
# Alat yang dibutuhkan (dipasang workflow, sama seperti CI Starling): Python 3.12+, JDK 25, Android SDK dengan
# build-tools 35.0.0, platform android-36 dan NDK 28.2.13676358, Rust (tools/ci/rustup_install.sh milik sumber)
# dengan target aarch64-linux-android, dan cargo-ndk 3.5.4.
#
# Pemakaian:
#   scripts/build-horizon-engine.sh --print-tag                 tanda Release untuk konfigurasi sekarang
#   scripts/build-horizon-engine.sh [--publish] [--force] [--work FOLDER]

set -euo pipefail

ROOT="$(cd "$(dirname "${BASH_SOURCE[0]}")/.." && pwd)"
CONFIG="${HORIZON_ENGINE_CONFIG:-$ROOT/horizon-engine.properties}"
BUNDLE_NAME="rust-engine-arm64-v8a.zip"

prop() {
  [ -f "$CONFIG" ] || return 0
  { tr -d '\r' < "$CONFIG" | grep -E "^[[:space:]]*$1[[:space:]]*=" || true; } \
    | tail -n 1 | sed -E 's/^[^=]*=[[:space:]]*//; s/[[:space:]]+$//'
}
die() { echo "build-horizon-engine: $*" >&2; exit 1; }

PUBLISH=0; FORCE=0; PRINT_TAG=0
[ "${HORIZON_ENGINE_FORCE:-}" = "true" ] && FORCE=1
WORK="${HORIZON_ENGINE_WORK:-}"
while [ $# -gt 0 ]; do
  case "$1" in
    --publish) PUBLISH=1; shift ;;
    --force) FORCE=1; shift ;;
    --print-tag) PRINT_TAG=1; shift ;;
    --work) [ $# -ge 2 ] || die "--work butuh folder."; WORK="$2"; shift 2 ;;
    -h | --help) awk 'NR > 1 && /^#/ { sub(/^# ?/, ""); print; next } NR > 1 { exit }' "$0"; exit 0 ;;
    *) die "Argumen tidak dikenal: $1" ;;
  esac
done

SOURCE_REPO="${HORIZON_ENGINE_SOURCE_REPO:-$(prop source_repo)}"
COMMIT="${HORIZON_ENGINE_COMMIT:-$(prop commit)}"
PROFILE="${HORIZON_ENGINE_PROFILE:-$(prop profile)}"
PROFILE="${PROFILE:-fast}"
PATCH_SET="${HORIZON_ENGINE_PATCH_SET:-$(prop patch_set)}"
SOURCE_DIR="${HORIZON_ENGINE_SOURCE_DIR-$(prop source_dir)}"
REPO="${HORIZON_ENGINE_RELEASE_REPO:-$(prop release_repo)}"
REVISION="$(prop revision)"; REVISION="${REVISION:-1}"
[ -n "$SOURCE_REPO" ] || die "source_repo kosong di $CONFIG."
if [ -n "$SOURCE_DIR" ]; then
  case "$SOURCE_DIR" in /* | *..*) die "source_dir harus jalur relatif di dalam repo (sekarang: '$SOURCE_DIR')." ;; esac
  [ -f "$ROOT/$SOURCE_DIR/Cargo.toml" ] || die "source_dir=$SOURCE_DIR tidak berisi Cargo.toml."
fi
printf '%s' "$COMMIT" | grep -Eq '^[0-9a-f]{40}$' || die "commit harus 40 digit heksadesimal (sekarang: '$COMMIT')."
case "$PROFILE" in fast | quick | release) ;; *) die "profile harus fast, quick, atau release." ;; esac

# 8 digit pertama hash isi patch (nama dan isi tiap .diff, urut nama). HARUS sama dengan patch_hash di fetch-horizon-engine.sh.
patch_hash() {
  local dir="$ROOT/third_party/horizon-patches/$PATCH_SET" list
  [ -n "$PATCH_SET" ] && [ -d "$dir" ] || { echo none; return; }
  list="$(mktemp)"
  ( cd "$dir"; export LC_ALL=C; shopt -s nullglob; for f in *.diff; do printf '%s\n' "$f"; cat "$f"; done ) > "$list"
  sha256sum "$list" | cut -c1-8
  rm -f "$list"
}
# 8 digit pertama hash ISI pohon sumber lokal (jalur dan isi tiap berkas, tanpa target/ dan .git). HARUS dihitung sama di mana pun
# (fetch-horizon-engine.sh memanggil skrip ini dengan --print-tag), jadi hanya ada satu implementasi.
local_hash() {
  local dir="$ROOT/$SOURCE_DIR" list
  list="$(mktemp)"
  ( cd "$dir"; export LC_ALL=C
    find . \( -name target -o -name .git \) -prune -o -type f -print | sort | while IFS= read -r f; do
      printf '%s  %s\n' "$(sha256sum "$f" | cut -d' ' -f1)" "$f"
    done ) > "$list"
  sha256sum "$list" | cut -c1-8
  rm -f "$list"
}

if [ -n "$SOURCE_DIR" ]; then
  PATCH_SET="local"
  PATCH_HASH="$(local_hash)"
  TAG="rust-engine-${COMMIT:0:8}-l${PATCH_HASH}-${PROFILE}-r${REVISION}"
else
  PATCH_HASH="$(patch_hash)"
  TAG="rust-engine-${COMMIT:0:8}-p${PATCH_HASH}-${PROFILE}-r${REVISION}"
fi

if [ "$PRINT_TAG" = 1 ]; then echo "$TAG"; exit 0; fi

if [ "$PUBLISH" = 1 ] && [ "$FORCE" = 0 ] && command -v gh > /dev/null 2>&1; then
  if gh release view "$TAG" --repo "$REPO" > /dev/null 2>&1; then
    echo "Release $TAG sudah ada di $REPO; dilewati (pakai --force untuk membangun ulang)."
    exit 0
  fi
fi

WORK="${WORK:-$ROOT/.engine-work}"
SRC="$WORK/src"
OUT="$WORK/out"
mkdir -p "$WORK" "$OUT"
rm -rf "$SRC" "$OUT"/*
if [ -n "$SOURCE_DIR" ]; then
  echo "Sumber LOKAL: $SOURCE_DIR (turunan $SOURCE_REPO @ $COMMIT), profil $PROFILE, isi $PATCH_HASH, tag $TAG"
else
  echo "Sumber: $SOURCE_REPO @ $COMMIT, profil $PROFILE, patch ${PATCH_SET:-tanpa} ($PATCH_HASH), tag $TAG"
fi

if [ -n "$SOURCE_DIR" ]; then
  # ---- 1+2. Sumber lokal: salin pohon repo (build_apk.py butuh pohon git yang bersih), tanpa patch ----
  mkdir -p "$SRC"
  cp -a "$ROOT/$SOURCE_DIR/." "$SRC/"
  rm -rf "$SRC/target" "$SRC/.git"
  git -C "$SRC" init -q
  git -C "$SRC" add -A -f > /dev/null
  git -C "$SRC" -c user.name=zynz -c user.email=zynz@localhost commit -q -m "engine/starling ($PATCH_HASH)" > /dev/null
else
  # ---- 1. Ambil sumber pada commit yang dipatok ----
  git init -q "$SRC"
  git -C "$SRC" remote add origin "$SOURCE_REPO"
  git -C "$SRC" fetch --depth 1 -q origin "$COMMIT" || die "commit $COMMIT tidak bisa diambil dari $SOURCE_REPO."
  git -C "$SRC" checkout -q FETCH_HEAD
  [ "$(git -C "$SRC" rev-parse HEAD)" = "$COMMIT" ] || die "commit yang terambil tidak sama dengan yang dipatok."

  # ---- 2. Terapkan perubahan Zynz ----
  if [ -n "$PATCH_SET" ] && [ -d "$ROOT/third_party/horizon-patches/$PATCH_SET" ]; then
    for p in "$ROOT/third_party/horizon-patches/$PATCH_SET"/*.diff; do
      [ -f "$p" ] || continue
      echo "Patch: $(basename "$p")"
      git -C "$SRC" apply --whitespace=nowarn "$p" || die "patch $(basename "$p") tidak cocok dengan commit ini; buat ulang patch-nya."
    done
  fi
fi

# ---- 3. Bangun dengan build_apk.py milik sumber (jalur yang sama dengan APK resmi Starling) ----
# ZYNZ_EMBEDDED dibaca patch 0002 dan 0003, dan ZYNZ_MSA_CLIENT_ID patch 0004, saat kompilasi (option_env!).
# ZYNZ_MSA_CLIENT_ID (opsional) dibaca patch 0004 saat kompilasi; tanpa itu login Microsoft tidak dikonfigurasi.
export ZYNZ_EMBEDDED=1
echo "Membangun: python3 packaging/android/build_apk.py --abi arm64-v8a --profile $PROFILE"
( cd "$SRC" && python3 packaging/android/build_apk.py --abi arm64-v8a --profile "$PROFILE" ) || die "build_apk.py gagal."
APK="$(ls "$SRC"/target/android/starling-*-arm64-v8a.apk 2> /dev/null | head -n 1)"
[ -f "$APK" ] || die "APK hasil build tidak ditemukan di $SRC/target/android."
echo "APK: $APK ($(wc -c < "$APK") byte)"

# ---- 4. Kemas ----
python3 "$ROOT/scripts/package-horizon-engine.py" \
  --src "$SRC" --apk "$APK" --out "$OUT/$BUNDLE_NAME" \
  --repo "$SOURCE_REPO" --commit "$COMMIT" --profile "$PROFILE" --patch-set "${PATCH_SET:-none}" --patch-hash "$PATCH_HASH" \
  --tag "$TAG"
( cd "$OUT" && sha256sum "$BUNDLE_NAME" > "$BUNDLE_NAME.sha256" )
cat "$OUT/$BUNDLE_NAME.sha256"

# ---- 5. Terbitkan ----
if [ "$PUBLISH" = 1 ]; then
  command -v gh > /dev/null 2>&1 || die "gh (GitHub CLI) tidak ada."
  gh release delete "$TAG" --repo "$REPO" --yes --cleanup-tag > /dev/null 2>&1 || true
  gh release create "$TAG" --repo "$REPO" --prerelease \
    --title "Mesin Rust ${COMMIT:0:8} ($PROFILE)" \
    --notes "Mesin Rust (Starling v0.9.3, commit dasar $COMMIT), profil $PROFILE, sumber ${SOURCE_DIR:-patch ${PATCH_SET:-none}} ($PATCH_HASH). Dibangun otomatis; dipasang ke APK Zynz oleh scripts/fetch-horizon-engine.sh." \
    "$OUT/$BUNDLE_NAME" "$OUT/$BUNDLE_NAME.sha256"
  echo "Terbit: $TAG"
else
  echo "Selesai (tanpa --publish): $OUT/$BUNDLE_NAME"
fi
