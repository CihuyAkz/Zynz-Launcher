#!/usr/bin/env python3
"""Mengemas hasil build_apk.py (Starling) menjadi paket mesin untuk Zynz Launcher.

Isi paket (zip):
  engine.properties          commit, profil, patch, dan SHA-256 tiap pustaka
  jniLibs/arm64-v8a/*.so     pustaka dari APK (mesin, peluncur java/javac, adrenotools, dst.); libc++ mesin dipisah sebagai libzynz_cxx_shared.so
  java/                      kelas Java Starling (SETELAH patch Zynz) + R.java pengarah ke R milik Zynz
  res/values/                resource nilai yang dipakai kelas Java (string diagnostik, folder, warna starling_*)
  assets/                    aset APK (prepare-kit.zip, lowbudget.zip, StarlingVisuals.zip, font)
  licenses/                  LICENSE (PolyForm Shield + Sunrise Additional Terms), LICENSING.md, THIRD_PARTY_NOTICES.md, dan LICENSES/ sumber

Kelas Java dikompilasi ulang di dalam modul Zynz karena resource id-nya harus cocok dengan R milik Zynz.
"""
import argparse
import hashlib
import re
import shutil
import subprocess
import sys
import tempfile
import zipfile
from pathlib import Path

ENGINE_PACKAGE = "io.github.juanluci.starling"
HOST_R = "com.movtery.zalithlauncher.R"


def sha256(path: Path) -> str:
    h = hashlib.sha256()
    with open(path, "rb") as f:
        for chunk in iter(lambda: f.read(1 << 20), b""):
            h.update(chunk)
    return h.hexdigest()


PRIVATE_CXX = "libzynz_cxx_shared.so"


def needed(lib: Path) -> list[str]:
    """Daftar NEEDED dari tabel dinamis ELF (readelf GNU bisa membaca ELF arsitektur apa pun)."""
    out = subprocess.run(["readelf", "-d", str(lib)], capture_output=True, text=True, check=True).stdout
    return re.findall(r"\(NEEDED\)\s+Shared library: \[([^\]]+)\]", out)


def isolate_cxx(libs: Path) -> list[str]:
    """Memberi mesin salinan libc++ sendiri (NDK mesin) dengan nama lain.

    Zynz membangun pustaka native-nya dengan APP_STL=c++_shared (NDK yang lebih lama) dan APK-nya sudah membawa
    libc++_shared.so itu. Salinan kedua bernama sama membuat build gagal (dua berkas di jalur yang sama), dan
    memakai yang lama untuk pustaka mesin berisiko tidak cocok. Jadi libc++ mesin diganti namanya (SONAME dan
    NEEDED diubah dengan patchelf) dan hanya dimuat oleh pustaka mesin."""
    cxx = libs / "libc++_shared.so"
    dependents = [lib for lib in sorted(libs.glob("*.so")) if lib != cxx and "libc++_shared.so" in needed(lib)]
    if not dependents:
        # Tidak ada yang memakainya: buang agar tidak bentrok dengan salinan milik Zynz.
        cxx.unlink(missing_ok=True)
        return []
    if not cxx.is_file():
        sys.exit("package: pustaka mesin butuh libc++_shared.so tetapi APK-nya tidak menyertakannya")
    target = libs / PRIVATE_CXX
    cxx.rename(target)
    subprocess.run(["patchelf", "--set-soname", PRIVATE_CXX, str(target)], check=True)
    for lib in dependents:
        subprocess.run(["patchelf", "--replace-needed", "libc++_shared.so", PRIVATE_CXX, str(lib)], check=True)
        if "libc++_shared.so" in needed(lib):
            sys.exit(f"package: {lib.name} masih bergantung pada libc++_shared.so")
    return [lib.name for lib in dependents]


def r_shim(java_dir: Path) -> str:
    """R.java untuk paket mesin: tiap R.<jenis>.<nama> yang dipakai kelas Java mengarah ke R milik Zynz."""
    used: dict[str, set[str]] = {}
    pattern = re.compile(r"(?<![\w.])R\.(\w+)\.(\w+)")
    for source in sorted(java_dir.rglob("*.java")):
        for kind, name in pattern.findall(source.read_text(encoding="utf-8")):
            used.setdefault(kind, set()).add(name)
    lines = [f"package {ENGINE_PACKAGE};", "", "/** Dibuat oleh scripts/package-horizon-engine.py: mengarahkan R mesin ke R milik Zynz. */",
             "public final class R {", "    private R() {}"]
    for kind in sorted(used):
        lines.append(f"    public static final class {kind} {{")
        lines.append(f"        private {kind}() {{}}")
        for name in sorted(used[kind]):
            lines.append(f"        public static final int {name} = {HOST_R}.{kind}.{name};")
        lines.append("    }")
    lines.append("}")
    return "\n".join(lines) + "\n"


def main() -> None:
    p = argparse.ArgumentParser()
    p.add_argument("--src", required=True, type=Path)
    p.add_argument("--apk", required=True, type=Path)
    p.add_argument("--out", required=True, type=Path)
    for name in ("repo", "commit", "profile", "patch-set", "patch-hash", "tag"):
        p.add_argument(f"--{name}", required=True)
    a = p.parse_args()

    stage = Path(tempfile.mkdtemp(prefix="engine-"))
    libs = stage / "jniLibs" / "arm64-v8a"
    libs.mkdir(parents=True)
    props = [
        "format=1",
        f"tag={a.tag}",
        f"source_repo={a.repo}",
        f"commit={a.commit}",
        f"profile={a.profile}",
        f"patch_set={a.patch_set}",
        f"patch_hash={a.patch_hash}",
        "abi=arm64-v8a",
    ]

    # 1. Pustaka dan aset dari APK
    with zipfile.ZipFile(a.apk) as apk:
        names = apk.namelist()
        so = [n for n in names if n.startswith("lib/arm64-v8a/") and n.endswith(".so")]
        if not any(n.endswith("/libsunrise_android.so") for n in so):
            sys.exit("package: libsunrise_android.so tidak ada di APK")
        for n in so:
            target = libs / Path(n).name
            target.write_bytes(apk.read(n))
        for n in names:
            if n.startswith("assets/") and not n.endswith("/"):
                target = stage / n
                target.parent.mkdir(parents=True, exist_ok=True)
                target.write_bytes(apk.read(n))
    isolated = isolate_cxx(libs)
    if isolated:
        print(f"libc++ mesin dipisah sebagai {PRIVATE_CXX} untuk: {', '.join(isolated)}")
    for lib in sorted(libs.glob("*.so")):
        props.append(f"sha256.{lib.name}={sha256(lib)}")

    # 2. Kelas Java (sudah ber-patch) dan R pengarah
    java_src = a.src / "packaging" / "android" / "java"
    java_dst = stage / "java"
    shutil.copytree(java_src, java_dst)
    (java_dst / Path(*ENGINE_PACKAGE.split("."))).mkdir(parents=True, exist_ok=True)
    (java_dst / Path(*ENGINE_PACKAGE.split(".")) / "R.java").write_text(r_shim(java_dst), encoding="utf-8")

    # 3. Resource nilai (tanpa ikon, latar ikon, dan shortcuts: milik Zynz sendiri)
    built_res = a.src / "target" / "android" / "res"
    for folder in ("values", "values-v31"):
        source = built_res / folder
        if not source.is_dir():
            continue
        target = stage / "res" / folder
        target.mkdir(parents=True, exist_ok=True)
        for xml in sorted(source.glob("*.xml")):
            # themes.xml: tema Starling.Game didefinisikan di resource Zynz sendiri (selalu ada, juga tanpa mesin).
            if xml.name in ("ic_launcher_background.xml", "themes.xml"):
                continue
            shutil.copyfile(xml, target / xml.name)
    if not (stage / "res" / "values" / "starling-colors.xml").is_file():
        sys.exit("package: starling-colors.xml tidak ada (build_apk.link_resources berubah?)")

    # 4. Lisensi
    lic = stage / "licenses"
    lic.mkdir()
    for name in ("LICENSE", "THIRD_PARTY_NOTICES.md", "LICENSING.md"):
        f = a.src / name
        if f.is_file():
            shutil.copyfile(f, lic / name)
    if (a.src / "LICENSES").is_dir():
        shutil.copytree(a.src / "LICENSES", lic / "LICENSES")

    (stage / "engine.properties").write_text("\n".join(props) + "\n", encoding="utf-8")
    a.out.parent.mkdir(parents=True, exist_ok=True)
    if a.out.exists():
        a.out.unlink()
    with zipfile.ZipFile(a.out, "w", zipfile.ZIP_DEFLATED, compresslevel=9) as z:
        for f in sorted(stage.rglob("*")):
            if f.is_file():
                z.write(f, f.relative_to(stage).as_posix())
    shutil.rmtree(stage, ignore_errors=True)
    print(f"Paket mesin: {a.out} ({a.out.stat().st_size} byte), {len(props)} baris properti")


if __name__ == "__main__":
    main()
