"""Install just the SDK components used by the Android build in the image."""
from concurrent.futures import ThreadPoolExecutor
from hashlib import sha1
from pathlib import Path
import shutil
from urllib.request import urlopen
import xml.etree.ElementTree as ET
from zipfile import ZipFile

base = "https://dl.google.com/android/repository/"
catalog = ET.fromstring(urlopen(base + "repository2-4.xml", timeout=60).read())


def install(spec):
    filename, destination = spec
    archive = next(a for a in catalog.iter("complete") if a.findtext("url") == filename)
    path = Path("/tmp", filename)
    with urlopen(base + filename, timeout=120) as src, path.open("wb") as target:
        shutil.copyfileobj(src, target)
    if sha1(path.read_bytes()).hexdigest() != archive.findtext("checksum"):
        raise ValueError(filename)
    root = Path("/opt/sdk", destination)
    root.mkdir(parents=True)
    with ZipFile(path) as package:
        for entry in package.infolist():
            if entry.is_dir():
                continue
            relative = Path(*Path(entry.filename).parts[1:])
            target = (root / relative).resolve()
            if not target.is_relative_to(root):
                raise ValueError(entry.filename)
            target.parent.mkdir(parents=True, exist_ok=True)
            with package.open(entry) as src, target.open("wb") as dst:
                shutil.copyfileobj(src, dst)
            if entry.external_attr >> 16 & 0o111:
                target.chmod(0o755)


with ThreadPoolExecutor() as pool:
    list(pool.map(install, [
        ("platform-37.0_r02.zip", "platforms/android-37.0"),
        ("build-tools_r36_linux.zip", "build-tools/36.0.0"),
    ]))
