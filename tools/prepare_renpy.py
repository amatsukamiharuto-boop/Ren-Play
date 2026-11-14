#!/usr/bin/env python3
"""
Menyiapkan runtime Ren'Py resmi untuk Ren'Play. Dijalankan di CI (atau lokal) SEBELUM Gradle.

    python3 tools/prepare_renpy.py <folder Ren'Py SDK> <root repo>

Yang dilakukan (meniru rapt/buildlib/rapt/build.py milik Ren'Py):
  1. Menyalin modul Android resmi  rapt/prototype/renpyandroid  ->  <repo>/renpyandroid
     (+ build.gradle sendiri yang kompatibel dengan AGP 8.7 / compileSdk 35, Constants.java, strings.xml)
  2. Membuat  app/src/main/assets/private.mp3  (tar.gz: main.py, renpy/, lib/python3.12)
  3. Menyalin renpy/common ke assets dengan awalan "x-" (aturan penamaan asset Ren'Py)
  4. Menulis  app/src/main/res/values/renpy_private.xml  (private_version = md5 private.mp3)
Semua hasilnya adalah file TURUNAN (jangan di-commit; sudah ada di .gitignore).
"""
import gzip
import hashlib
import os
import shutil
import sys
import tarfile
from pathlib import Path

SKIP_EXT = (".rpy", ".pyo", ".pyx", ".pxd", ".bak", ".swp")   # dari rapt/blocklist.txt


def excluded(rel: str) -> bool:
    parts = rel.replace("\\", "/").split("/")
    if parts[0] == "include":
        return True
    if any(p.startswith(".") for p in parts):
        return True
    name = parts[-1]
    return name.endswith("~") or name.lower().endswith(SKIP_EXT)


def copy_filtered(src: Path, dst: Path, skip_top=()):
    for dirpath, dirnames, filenames in os.walk(src):
        rel_dir = Path(dirpath).relative_to(src)
        if str(rel_dir) == ".":
            dirnames[:] = [d for d in dirnames if d not in skip_top]
        dirnames[:] = [d for d in dirnames if not excluded(str(rel_dir / d))]
        (dst / rel_dir).mkdir(parents=True, exist_ok=True)
        for f in filenames:
            rel = str(rel_dir / f)
            if not excluded(rel):
                shutil.copy2(Path(dirpath) / f, dst / rel_dir / f)


def eliminate_pycache(d: Path):
    """__pycache__/x.cpython-312.pyc -> x.pyc (dan hapus x.py bila pyc-nya ada), seperti rapt."""
    for p in list(d.glob("**/__pycache__/*.pyc")):
        name = p.stem.partition(".")[0]
        target = p.parent.parent / (name + ".pyc")
        if target.exists():
            target.unlink()
        p.rename(target)
        py = p.parent.parent / (name + ".py")
        if py.exists():
            py.unlink()
    for p in list(d.glob("**/__pycache__")):
        try:
            p.rmdir()
        except OSError:
            pass


def make_tar(fn: Path, src: Path):
    def flt(ti):
        ti.uid = ti.gid = 0
        ti.uname = ti.gname = ""
        return ti

    with tarfile.open(fn, "w:gz", format=tarfile.GNU_FORMAT) as tf:
        for dirpath, dirnames, filenames in os.walk(src):
            dirnames.sort()
            rel_dir = Path(dirpath).relative_to(src)
            if str(rel_dir) != ".":
                tf.add(dirpath, rel_dir.as_posix(), recursive=False, filter=flt)
            for f in sorted(filenames):
                tf.add(os.path.join(dirpath, f), (rel_dir / f).as_posix(), recursive=False, filter=flt)


def rename_assets(assets: Path):
    """Ren'Py memakai banyak nama yang tidak valid sebagai asset Android: beri awalan 'x-'."""
    for dirpath, dirnames, filenames in os.walk(assets, topdown=False):
        names = sorted(dirnames + filenames, key=len, reverse=True)
        for fn in names:
            if fn[0] == ".":
                continue
            old = os.path.join(dirpath, fn)
            new = os.path.join(dirpath, "x-" + fn)
            os.rename(old, new)
            if not new.endswith(".gz"):
                continue
            # AAPT meng-gunzip file .gz; gzip dua kali agar hasil akhirnya tetap .gz.
            old, new = new, new + ".gz"
            with open(old, "rb") as s, gzip.open(new, "wb") as o:
                shutil.copyfileobj(s, o)
            os.unlink(old)


LIB_GRADLE = """\
plugins {
    id "com.android.library"
}

android {
    namespace = "org.renpy.android"
    compileSdk = 35

    defaultConfig {
        minSdk = 21
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }
}

dependencies {
    api "com.google.android.play:asset-delivery:2.3.0"
    implementation "androidx.activity:activity:1.9.3"
    implementation "org.slf4j:slf4j-api:2.0.17-0"
    implementation "uk.uuid.slf4j:slf4j-android:2.0.17-0"
}
"""

CONSTANTS_JAVA = """\
package org.renpy.android;

public class Constants {
    public static String store = "none";
    public static String assetPacks[] = { };
}
"""


def sizeof(p: Path) -> int:
    return sum(f.stat().st_size for f in p.rglob("*") if f.is_file())


def main():
    if len(sys.argv) != 3:
        sys.exit(__doc__)
    sdk, root = Path(sys.argv[1]).resolve(), Path(sys.argv[2]).resolve()
    rapt = sdk / "rapt"
    for need in (sdk / "renpy.py", sdk / "renpy", sdk / "lib" / "python3.12", rapt / "prototype" / "renpyandroid"):
        if not need.exists():
            sys.exit(f"ERROR: tidak ditemukan: {need}")

    print("== Isi tingkat atas SDK:", sorted(p.name for p in sdk.iterdir()))
    print("== lib/:", sorted(p.name for p in (sdk / "lib").iterdir()))

    # 1. Modul Android resmi ---------------------------------------------------------------
    mod = root / "renpyandroid"
    if mod.exists():
        shutil.rmtree(mod)
    shutil.copytree(rapt / "prototype" / "renpyandroid", mod)
    (mod / "build.gradle").write_text(LIB_GRADLE)
    java_dir = mod / "src/main/java/org/renpy/android"
    (java_dir / "Constants.java").write_text(CONSTANTS_JAVA)
    res_values = mod / "src/main/res/values"
    res_values.mkdir(parents=True, exist_ok=True)
    (res_values / "strings.xml").write_text(
        "<resources>\n    <string name=\"app_name\">Ren\\'Py Android</string>\n</resources>\n")
    jni = mod / "src/main/jniLibs"
    print("== jniLibs:", {p.name: sorted(f.name for f in p.iterdir()) for p in jni.iterdir()})

    # 2. private.mp3 -----------------------------------------------------------------------
    work = root / "build" / "renpy-stage"
    if work.exists():
        shutil.rmtree(work)
    private = work / "private"
    private.mkdir(parents=True)

    shutil.copy2(sdk / "renpy.py", private / "main.py")
    copy_filtered(sdk / "renpy", private / "renpy", skip_top=("common",))
    eliminate_pycache(private / "renpy")
    copy_filtered(sdk / "lib" / "python3.12", private / "lib" / "python3.12")
    eliminate_pycache(private / "lib" / "python3.12")

    app_main = root / "app" / "src" / "main"
    assets = app_main / "assets"
    assets.mkdir(parents=True, exist_ok=True)
    mp3 = assets / "private.mp3"
    mp3.unlink(missing_ok=True)
    make_tar(mp3, private)
    version = hashlib.md5(mp3.read_bytes()).hexdigest()
    print(f"== private.mp3: {mp3.stat().st_size / 1e6:.1f} MB, version {version}")

    # 3. renpy/common -> assets (dengan awalan x-) -------------------------------------------
    stage_assets = work / "assets"
    (stage_assets / "renpy").mkdir(parents=True)
    copy_filtered(sdk / "renpy" / "common", stage_assets / "renpy" / "common")
    n_rpyc = sum(1 for _ in (stage_assets / "renpy" / "common").rglob("*.rpyc"))
    n_all = sum(1 for f in (stage_assets / "renpy" / "common").rglob("*") if f.is_file())
    print(f"== renpy/common: {n_all} file, {n_rpyc} .rpyc")
    if n_rpyc == 0:
        print("PERINGATAN: tidak ada .rpyc di renpy/common (script .rpy diabaikan oleh blocklist).")
    rename_assets(stage_assets)

    for old in assets.glob("x-*"):
        shutil.rmtree(old) if old.is_dir() else old.unlink()
    for item in stage_assets.iterdir():
        shutil.move(str(item), assets / item.name)

    # 4. string resource ---------------------------------------------------------------------
    values = app_main / "res" / "values"
    values.mkdir(parents=True, exist_ok=True)
    (values / "renpy_private.xml").write_text(
        "<resources>\n"
        f"    <string name=\"private_version\">{version}</string>\n"
        "    <string name=\"appName\">Ren\\'Play</string>\n"
        "    <string name=\"iconName\">Ren\\'Play</string>\n"
        "</resources>\n")

    # Diagnostik untuk log CI ---------------------------------------------------------------
    dyn = sdk / "lib" / "python3.12" / "lib-dynload"
    print("== lib-dynload:", sorted(p.name for p in dyn.iterdir())[:40] if dyn.exists() else "(tidak ada)")
    andr = sdk / "lib" / "python3.12" / "android"
    print("== lib/python3.12/android:", sorted(p.name for p in andr.iterdir()) if andr.exists() else "(tidak ada)")
    sos = [str(p.relative_to(sdk)) for p in sdk.rglob("*.so")]
    print(f"== {len(sos)} file .so di SDK, contoh:", sos[:15])
    print("== OK")


if __name__ == "__main__":
    main()
