"""Reproducibly add the source-built review module to the unmodified official ReFra APK.
The upstream DEX, resources, models and native libraries are retained; no APK decompilation.
Requires JDK17, Android build tools35+, platform35+, and pyaxmlparser on the build host.
"""
import argparse,copy,hashlib,json,os,re,subprocess,sys,zipfile
from pathlib import Path
import xml.etree.ElementTree as ET

NS='http://schemas.android.com/apk/res/android'
ET.register_namespace('android',NS)
def android(name):return '{'+NS+'}'+name
def run(*args,cwd=None):
    result=subprocess.run([str(a) for a in args],cwd=cwd)
    if result.returncode:raise RuntimeError('Build tool failed: '+str(args[0]))

def modify_manifest(xml):
    root=ET.fromstring(xml)
    if root.get('package')!='com.dot.gallery':raise RuntimeError('Unexpected upstream package')
    app=root.find('application')
    if app is None:raise RuntimeError('Application element missing')
    expected='com.dot.gallery.feature_node.presentation.main.MainActivity'
    found=False
    for activity in app.findall('activity'):
        name=activity.get(android('name'),'')
        if name==expected or name=='.feature_node.presentation.main.MainActivity':
            found=True
            for intent in activity.findall('intent-filter'):
                for category in list(intent.findall('category')):
                    if category.get(android('name'))=='android.intent.category.LAUNCHER':intent.remove(category)
    if not found:raise RuntimeError('Upstream launcher changed; inspect before patching')
    # Honest, human-visible fork version. Never increase upstream minimum SDK.
    root.set(android('versionName'),'5.2.2-shiguang.4')
    root.set(android('versionCode'),'5220144')
    if app.find("activity[@{%s}name='cn.shiguang.refra.ReviewActivity']"%NS) is not None:raise RuntimeError('Module already installed')
    activity=ET.SubElement(app,'activity',{android('name'):'cn.shiguang.refra.ReviewActivity',android('label'):'ReFra 拾光整理',android('exported'):'true',android('launchMode'):'singleTop',android('configChanges'):'orientation|screenSize',android('theme'):'@android:style/Theme.Material.Light.NoActionBar',android('enableOnBackInvokedCallback'):'false'})
    launch=ET.SubElement(activity,'intent-filter')
    ET.SubElement(launch,'action',{android('name'):'android.intent.action.MAIN'})
    ET.SubElement(launch,'category',{android('name'):'android.intent.category.LAUNCHER'})
    share=ET.SubElement(activity,'intent-filter')
    for action in ['android.intent.action.SEND','android.intent.action.SEND_MULTIPLE']:ET.SubElement(share,'action',{android('name'):action})
    ET.SubElement(share,'category',{android('name'):'android.intent.category.DEFAULT'})
    ET.SubElement(share,'data',{android('mimeType'):'image/*'})
    # AXML decoders return resource IDs such as @7F120001; aapt expects @0x7f120001.
    for node in root.iter():
        for key,value in list(node.attrib.items()):
            if re.fullmatch(r'@[0-9A-Fa-f]{8}',value):node.set(key,'@0x'+value[1:].lower())
    return ET.tostring(root,encoding='utf-8',xml_declaration=True)

def signature(node):
    return node.tag,tuple(sorted(node.attrib.items())),(node.text or '').strip(),tuple(signature(n) for n in node)

def main():
    p=argparse.ArgumentParser()
    p.add_argument('--base',required=True);p.add_argument('--java-home',required=True);p.add_argument('--build-tools',required=True);p.add_argument('--android-jar',required=True);p.add_argument('--output',required=True)
    args=p.parse_args();root=Path(__file__).resolve().parent;build=root/'build';build.mkdir(exist_ok=True)
    base=Path(args.base).resolve();output=Path(args.output).resolve();jdk=Path(args.java_home).resolve();tools=Path(args.build_tools).resolve();platform=Path(args.android_jar).resolve()
    if output.exists():raise RuntimeError('Output exists; choose a new versioned filename')
    output.parent.mkdir(parents=True,exist_ok=True)
    java=jdk/'bin/java.exe'
    checked=subprocess.run([str(java),'-jar',str(tools/'lib/apksigner.jar'),'verify','--print-certs',str(base)],capture_output=True,check=True)
    certificate=re.search(r'certificate SHA-256 digest: ([a-f0-9]+)',checked.stdout.decode('utf-8','replace'))
    expected='784605dd5075be058278a5425cbde5213162cbb4591b4428f44e75e08cc6438a'
    if certificate is None or certificate.group(1)!=expected:raise RuntimeError('Base APK signer does not match the upstream published certificate')
    print('Verified upstream publisher certificate:',expected,flush=True)
    # Build-time decoder only. No third-party Python package is shipped in the APK.
    from pyaxmlparser.axmlprinter import AXMLPrinter
    with zipfile.ZipFile(base) as z:
        original_binary=z.read('AndroidManifest.xml')
        manifest=AXMLPrinter(original_binary).get_xml()
        decoded=manifest.decode('utf-8') if isinstance(manifest,bytes) else manifest
        (build/'upstream-manifest.xml').write_text(decoded,encoding='utf-8')
        modified=modify_manifest(decoded)
        dex_numbers=[1 if n=='classes.dex' else int(re.fullmatch(r'classes(\d+)\.dex',n).group(1)) for n in z.namelist() if n=='classes.dex' or re.fullmatch(r'classes\d+\.dex',n)]
        dex_name='classes'+str(max(dex_numbers)+1)+'.dex'
    (build/'AndroidManifest.xml').write_bytes(modified)
    classes=build/'classes';dex=build/'dex';classes.mkdir(exist_ok=True);dex.mkdir(exist_ok=True)
    run(jdk/'bin/javac.exe','-encoding','UTF-8','--release','8','-cp',platform,'-d',classes,*sorted(root.glob('src/**/*.java')))
    run(java,'-cp',tools/'lib/d8.jar','com.android.tools.r8.D8','--lib',platform,'--min-api','29','--output',dex,*sorted(classes.glob('**/*.class')))
    complete=ET.fromstring(modified)
    activity=next(n for n in complete.find('application').findall('activity') if n.get(android('name'))=='cn.shiguang.refra.ReviewActivity')
    overlay=ET.Element('manifest',{'package':'com.dot.gallery'})
    ET.SubElement(overlay,'uses-sdk',{android('minSdkVersion'):'29',android('targetSdkVersion'):'37'})
    ET.SubElement(overlay,'application').append(copy.deepcopy(activity))
    (build/'activity-overlay.xml').write_bytes(ET.tostring(overlay,encoding='utf-8',xml_declaration=True))
    run(tools/'aapt2.exe','link','-I',platform,'--manifest',build/'activity-overlay.xml','-o',build/'manifest-only.apk')
    with zipfile.ZipFile(build/'manifest-only.apk') as z:overlay_binary=z.read('AndroidManifest.xml')
    sys.path.insert(0,str(root))
    from merge_axml import merge
    new_manifest=merge(original_binary,overlay_binary)
    original_tree=ET.fromstring(AXMLPrinter(original_binary).get_xml())
    final_tree=ET.fromstring(AXMLPrinter(new_manifest).get_xml())
    if original_tree.find('application').attrib!=final_tree.find('application').attrib:raise RuntimeError('Upstream application resources changed')
    for kind in ['uses-permission','permission','uses-sdk','queries']:
        if [signature(n) for n in original_tree.findall(kind)]!=[signature(n) for n in final_tree.findall(kind)]:raise RuntimeError('Upstream manifest data changed: '+kind)
    old_app=original_tree.find('application');new_app=final_tree.find('application')
    for kind in ['activity','activity-alias','provider','receiver','service','meta-data']:
        old_nodes=[signature(n) for n in old_app.findall(kind)]
        new_nodes=[signature(n) for n in new_app.findall(kind) if n.get(android('name'))!='cn.shiguang.refra.ReviewActivity']
        if old_nodes!=new_nodes:raise RuntimeError('Upstream component changed: '+kind)
    (build/'personal-manifest.axml').write_bytes(new_manifest)
    print('Typed manifest merge verified: all original components and resource references preserved',flush=True)
    unsigned=build/'personal-unsigned.apk';kept=0
    with zipfile.ZipFile(base) as source,zipfile.ZipFile(unsigned,'w',allowZip64=True) as target:
        for info in source.infolist():
            if info.filename=='AndroidManifest.xml' or re.match(r'META-INF/.*\.(SF|RSA|DSA|EC)$',info.filename,re.I) or info.filename=='META-INF/MANIFEST.MF':continue
            item=copy.copy(info);item.extra=b''
            with source.open(info) as src,target.open(item,'w') as dest:
                import shutil
                shutil.copyfileobj(src,dest,1024*1024)
            kept+=1
            if kept%250==0:print('Retained upstream entries:',kept,flush=True)
        target.writestr('AndroidManifest.xml',new_manifest,compress_type=zipfile.ZIP_DEFLATED)
        target.write(dex/'classes.dex',dex_name,compress_type=zipfile.ZIP_DEFLATED)
        for name in ['NOTICE.txt','licenses/REFRA-APACHE-2.0.txt']:
            path=root/name
            if path.exists():target.write(path,'assets/shiguang-module/'+name,compress_type=zipfile.ZIP_DEFLATED)
        for asset in sorted((root/'assets').rglob('*')):
            if asset.is_file():target.write(asset,asset.relative_to(root).as_posix(),compress_type=zipfile.ZIP_DEFLATED)
    aligned=build/'personal-aligned.apk'
    run(tools/'zipalign.exe','-P','16','-f','4',unsigned,aligned)
    signing=root/'signing';signing.mkdir(exist_ok=True);password=signing/'password.txt';key=signing/'personal.p12'
    if not key.exists():
        import secrets
        password.write_text(secrets.token_hex(32),encoding='ascii')
        run(jdk/'bin/keytool.exe','-genkeypair','-storetype','PKCS12','-keystore',key,'-storepass:file',password,'-alias','refra-personal','-keyalg','RSA','-keysize','2048','-validity','10000','-dname','CN=ReFra Personal Review')
    run(java,'-jar',tools/'lib/apksigner.jar','sign','--ks',key,'--ks-pass','file:'+str(password),'--out',output,aligned)
    run(java,'-jar',tools/'lib/apksigner.jar','verify','--verbose',output)
    run(tools/'zipalign.exe','-c','-P','16','4',output)
    record={'base_sha256':hashlib.sha256(base.read_bytes()).hexdigest(),'output_sha256':hashlib.sha256(output.read_bytes()).hexdigest(),'added_dex':dex_name,'retained_entries':kept,'method':'Retain official offline WithML arm64 APK payload; compile and add independent Java review activity; rebuild manifest and re-sign. Not a full upstream Gradle build.'}
    (build/'verification.json').write_text(json.dumps(record,indent=2),encoding='utf-8')
    print('Build complete:',output,flush=True)
if __name__=='__main__':main()
