import io
import os
from pathlib import Path
import subprocess
import tempfile
from urllib.request import urlopen
from zipfile import ZipFile


def download(url):
    with urlopen(url, timeout=20) as response:
        return response.read()


def run(*args):
    subprocess.run(args, check=True)


def build():
    base = Path(__file__).resolve().parent
    local_apps = Path(os.environ["LOCALAPPDATA"])
    sdk = Path(os.environ.get("ANDROID_HOME", local_apps / "Android" / "Sdk"))
    platform = sdk / "platforms" / "android-36" / "android.jar"
    tools = sdk / "build-tools" / "36.0.0"
    key = Path(os.environ.get(
        "XIAOMI_COLORS_KEYSTORE", local_apps / "XiaomiRearCards" / "debug.keystore"
    ))
    key_alias = os.environ.get("XIAOMI_COLORS_KEY_ALIAS", "androiddebugkey")
    apk = base / "Xiaomi-Colors-261.apk"

    with tempfile.TemporaryDirectory(prefix="xiaomi-color-build-") as temporary:
        work = Path(temporary)
        classes = work / "classes"
        dex = work / "dex"
        generated = work / "generated"
        jar = work / "classes.jar"
        unsigned = work / "unsigned.apk"
        aligned = work / "aligned.apk"
        for directory in (classes, dex, generated):
            directory.mkdir()

        libraries = []
        version = "13.1.5"
        for dependency in ("api", "provider", "aidl", "shared"):
            url = (f"https://repo.maven.apache.org/maven2/dev/rikka/shizuku/"
                   f"{dependency}/{version}/{dependency}-{version}.aar")
            with ZipFile(io.BytesIO(download(url))) as archive:
                library = work / f"shizuku-{dependency}.jar"
                library.write_bytes(archive.read("classes.jar"))
                libraries.append(library)

        annotations = work / "annotations.jar"
        annotations.write_bytes(download(
            "https://dl.google.com/dl/android/maven2/androidx/annotation/annotation/1.3.0/annotation-1.3.0.jar"
        ))
        aidl = base / "aidl"
        run(tools / "aidl.exe", "-I" + str(aidl), "-o" + str(generated),
            aidl / "ro" / "local" / "xiaomicolors" / "IColorProfileWriter.aidl")
        classpath = os.pathsep.join(str(path) for path in [platform, *libraries, annotations])
        run("javac", "--release", "17", "-encoding", "UTF-8", "-classpath", classpath,
            "-d", classes, *base.glob("*.java"), *generated.rglob("*.java"))
        run("jar", "cf", jar, "-C", classes, ".")
        run(tools / "d8.bat", "--lib", platform, "--classpath", annotations,
            "--min-api", "34", "--output", dex, jar, *libraries)
        run(tools / "aapt2.exe", "link", "-I", platform, "--manifest",
            base / "AndroidManifest.xml", "-o", unsigned)
        shizuku_license = download(
            "https://raw.githubusercontent.com/RikkaApps/Shizuku-API/"
            "5ab1d6f844ca6d24fff691bdaa3bc44c308ce1ca/LICENSE"
        )
        with ZipFile(unsigned, "a") as archive:
            archive.write(dex / "classes.dex", "classes.dex")
            archive.writestr("assets/licenses/Shizuku-API.txt", shizuku_license)
        run(tools / "zipalign.exe", "-f", "4", unsigned, aligned)
        signer = tools / "apksigner.bat"
        signing_password = []
        if "XIAOMI_COLORS_KEYSTORE_PASSWORD" in os.environ:
            signing_password = ["--ks-pass", "env:XIAOMI_COLORS_KEYSTORE_PASSWORD"]
        run(signer, "sign", "--ks", key, "--ks-key-alias", key_alias,
            *signing_password, "--v4-signing-enabled", "false", "--out", apk, aligned)
        run(signer, "verify", apk)
    return apk


if __name__ == "__main__":
    print(build())
