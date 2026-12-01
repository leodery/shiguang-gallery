from pathlib import Path
import importlib.util,sys,unittest,xml.etree.ElementTree as ET
ROOT=Path(__file__).resolve().parents[1];sys.path.insert(0,str(ROOT))
from merge_axml import merge,chunks,pool,strings
from pyaxmlparser.axmlprinter import AXMLPrinter
def signature(node):return node.tag,tuple(sorted(node.attrib.items())),(node.text or '').strip(),tuple(signature(n) for n in node)
A=lambda k:'{http://schemas.android.com/apk/res/android}'+k
class BinaryManifestTests(unittest.TestCase):
    def setUp(self):
        self.original=(ROOT/'tests/upstream-manifest.axml').read_bytes()
        self.overlay=(ROOT/'tests/review-activity-overlay.axml').read_bytes()
        self.merged=merge(self.original,self.overlay)
        self.old=ET.fromstring(AXMLPrinter(self.original).get_xml());self.new=ET.fromstring(AXMLPrinter(self.merged).get_xml())
    def test_original_components_and_resource_types(self):
        self.assertEqual(self.old.find('application').attrib,self.new.find('application').attrib)
        for kind in ['activity','activity-alias','provider','receiver','service','meta-data']:
            old=[signature(n) for n in self.old.find('application').findall(kind)]
            new=[signature(n) for n in self.new.find('application').findall(kind) if n.get(A('name'))!='cn.shiguang.refra.ReviewActivity']
            self.assertEqual(old,new)
    def test_original_binary_nodes_are_an_unchanged_subsequence(self):
        old=[]
        old_strings=strings(next(c for k,c in chunks(self.original) if k==1))
        import struct
        for k,c in chunks(self.original):
            if k in [1,0x180]:continue
            if k==0x102 and old_strings[struct.unpack_from('<I',c,20)[0]]=='manifest':continue
            old.append(c)
        new=[c for k,c in chunks(self.merged)];cursor=0
        for node in old:
            while cursor<len(new) and new[cursor]!=node:cursor+=1
            self.assertLess(cursor,len(new));cursor+=1
    def test_no_permission_or_min_sdk_change(self):
        for kind in ['uses-permission','permission','uses-sdk','queries']:self.assertEqual([signature(n) for n in self.old.findall(kind)],[signature(n) for n in self.new.findall(kind)])
        self.assertFalse(any(n.get(A('name'))=='android.permission.INTERNET' for n in self.new.findall('uses-permission')))
    def test_new_activity_routes_and_version(self):
        added=[n for n in self.new.find('application').findall('activity') if n.get(A('name'))=='cn.shiguang.refra.ReviewActivity'];self.assertEqual(len(added),1)
        self.assertEqual(added[0].get(A('label')),'ReFra 拾光整理')
        self.assertEqual({n.get(A('name')) for n in added[0].iter('action')},{'android.intent.action.MAIN','android.intent.action.SEND','android.intent.action.SEND_MULTIPLE'})
        self.assertEqual(self.new.get(A('versionName')),'5.2.2-shiguang.8');self.assertEqual(int(self.new.get(A('versionCode')),0),5220148)
    def test_utf8_pool_handles_chinese_and_supplementary_characters(self):
        values=['plain','照片分类','𝄞','a'*180];self.assertEqual(strings(pool(values)),values)
    def test_invalid_document_rejected(self):
        with self.assertRaises(ValueError):merge(b'not AXML',self.overlay)
if __name__=='__main__':unittest.main()
