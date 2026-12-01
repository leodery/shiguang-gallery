"""Apply the same independently built review module to a full upstream 5.2.2 checkout."""
from pathlib import Path
import argparse,importlib.util,shutil,xml.etree.ElementTree as ET
def main():
    p=argparse.ArgumentParser();p.add_argument('upstream');args=p.parse_args()
    root=Path(__file__).resolve().parent;upstream=Path(args.upstream).resolve();manifest=upstream/'app/src/main/AndroidManifest.xml'
    if not manifest.exists():raise SystemExit('Not a ReFra 5.2.2 checkout')
    target=upstream/'app/src/main/java/cn/shiguang/refra'
    if target.exists():raise SystemExit('Target module already exists; do not overwrite edits')
    spec=importlib.util.spec_from_file_location('builder',root/'build_personal.py');builder=importlib.util.module_from_spec(spec);spec.loader.exec_module(builder)
    original=manifest.read_bytes();xml=ET.fromstring(original);xml.set('package','com.dot.gallery')
    modified=ET.fromstring(builder.modify_manifest(ET.tostring(xml)))
    # Source Gradle build owns namespace and version declarations.
    modified.attrib.pop('package',None)
    modified.attrib.pop(builder.android('versionCode'),None);modified.attrib.pop(builder.android('versionName'),None)
    backup=manifest.with_name('AndroidManifest.before-shiguang.xml')
    if backup.exists():raise SystemExit('Manifest backup already exists')
    backup.write_bytes(original);target.parent.mkdir(parents=True,exist_ok=True)
    shutil.copytree(root/'src/cn/shiguang/refra',target)
    for asset in (root/'assets').rglob('*'):
        if asset.is_file():
            destination=upstream/'app/src/main/assets'/asset.relative_to(root/'assets')
            destination.parent.mkdir(parents=True,exist_ok=True)
            if destination.exists() and destination.read_bytes()!=asset.read_bytes():raise SystemExit('Existing category assets differ; not overwriting')
            shutil.copy2(asset,destination)
    manifest.write_bytes(ET.tostring(modified,encoding='utf-8',xml_declaration=True))
    print('Module applied. Original manifest backed up. Use the upstream documented Gradle/NDK toolchain for a full source build.')
if __name__=='__main__':main()
