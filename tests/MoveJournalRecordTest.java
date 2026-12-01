package cn.shiguang.refra;

import org.json.JSONObject;
public class MoveJournalRecordTest {
    public static void main(String[] args)throws Exception{FolderMovePolicy.Snapshot s=new FolderMovePolicy.Snapshot();s.id=100;s.uri="content://media/external/images/media/100";s.path="DCIM/Camera/";s.name="照片 001.jpg";s.size=1234567;s.date=1700000000;s.generation=987;s.mime="image/jpeg";MoveJournal.Item item=new MoveJournal.Item();item.before=s;item.label="人物";item.target=FolderMovePolicy.destination(item.label);item.targetName=s.name;item.sourceRow=42;
        JSONObject encoded=MoveJournal.encode(item);MoveJournal.Item decoded=MoveJournal.decode(new JSONObject(encoded.toString()));if(!decoded.before.sameSource(s)||!decoded.target.equals(item.target)||decoded.after!=null||decoded.sourceRow!=42)throw new AssertionError("planned journal record round trip");
        FolderMovePolicy.Snapshot after=MoveJournal.snap(MoveJournal.snap(s));after.path=item.target;after.generation++;after.date++;item.after=after;item.note="中断后已核验";decoded=MoveJournal.decode(new JSONObject(MoveJournal.encode(item).toString()));if(!decoded.after.sameSource(after)||!decoded.before.path.equals("DCIM/Camera/")||!decoded.note.equals(item.note))throw new AssertionError("original and observed destinations preserved");
        boolean rejected=false;try{MoveJournal.decode(new JSONObject("{}"));}catch(Exception expected){rejected=true;}if(!rejected)throw new AssertionError("corrupt journal cannot become a move plan");System.out.println("PASS: 3 persistent journal record round-trip / invalid-record checks");}
}
