from pathlib import Path
import importlib.util,unittest,xml.etree.ElementTree as ET
ROOT=Path(__file__).resolve().parents[1]
spec=importlib.util.spec_from_file_location('builder',ROOT/'build_personal.py');builder=importlib.util.module_from_spec(spec);spec.loader.exec_module(builder)
A=builder.android
class ManifestTests(unittest.TestCase):
    def setUp(self):
        self.original=ET.fromstring((ROOT/'tests/upstream-manifest-fixture.xml').read_text(encoding='utf-8'))
        self.original.set('package','com.dot.gallery')
        self.original.set(A('versionName'),'5.2.2');self.original.set(A('versionCode'),'522014')
        for node in list(self.original.findall('uses-permission')):
            if node.get(A('name'))=='android.permission.INTERNET':self.original.remove(node)
        self.result=ET.fromstring(builder.modify_manifest(ET.tostring(self.original)))
    def test_application_and_providers_preserved(self):
        old=self.original.find('application');new=self.result.find('application')
        self.assertEqual(old.attrib,new.attrib)
        self.assertEqual([ET.tostring(x) for x in old.findall('provider')],[ET.tostring(x) for x in new.findall('provider')])
    def test_no_network_or_permission_changes(self):
        old=[x.attrib for x in self.original.findall('uses-permission')];new=[x.attrib for x in self.result.findall('uses-permission')]
        self.assertEqual(old,new);self.assertNotIn('android.permission.INTERNET',[x[A('name')] for x in new])
    def test_share_and_launcher_routes_added(self):
        added=[n for n in self.result.find('application').findall('activity') if n.get(A('name'))=='cn.shiguang.refra.ReviewActivity']
        self.assertEqual(len(added),1);self.assertEqual(added[0].get(A('exported')),'true')
        actions={n.get(A('name')) for n in added[0].iter('action')}
        self.assertEqual(actions,{'android.intent.action.MAIN','android.intent.action.SEND','android.intent.action.SEND_MULTIPLE'})
    def test_original_alias_and_components_preserved(self):
        old=self.original.find('application');new=self.result.find('application')
        for kind in ['activity-alias','service','receiver','meta-data']:
            self.assertEqual([ET.tostring(x) for x in old.findall(kind)],[ET.tostring(x) for x in new.findall(kind)])
    def test_resource_ids_remain_numeric_references(self):
        app=self.original.find('application');app.set(A('icon'),'@7F120001')
        result=ET.fromstring(builder.modify_manifest(ET.tostring(self.original)))
        self.assertEqual(result.find('application').get(A('icon')),'@0x7f120001')
    def test_reject_wrong_base_or_missing_launcher(self):
        self.original.set('package','other.package')
        with self.assertRaises(RuntimeError):builder.modify_manifest(ET.tostring(self.original))
        self.original.set('package','com.dot.gallery')
        for node in list(self.original.find('application').findall('activity')):self.original.find('application').remove(node)
        with self.assertRaises(RuntimeError):builder.modify_manifest(ET.tostring(self.original))
    def test_reject_double_install(self):
        with self.assertRaises(RuntimeError):builder.modify_manifest(ET.tostring(self.result))
if __name__=='__main__':unittest.main()
