package cn.shiguang.refra;

import android.content.*;
import android.database.Cursor;
import android.database.sqlite.*;
import org.json.*;
import java.util.*;

/** Durable per-file intent and results, recorded before any MediaStore mutation. */
final class MoveJournal extends SQLiteOpenHelper {
    static final class Item {long row,job,sourceRow;String label,target,targetName,state="PLANNED",note="";FolderMovePolicy.Snapshot before,after;}
    MoveJournal(Context c){super(c,"shiguang-folder-moves-v1.db",null,1);}
    public void onCreate(SQLiteDatabase db){db.execSQL("CREATE TABLE jobs (id INTEGER PRIMARY KEY AUTOINCREMENT, created INTEGER NOT NULL, kind TEXT NOT NULL, summary TEXT NOT NULL)");db.execSQL("CREATE TABLE items (id INTEGER PRIMARY KEY AUTOINCREMENT, job INTEGER NOT NULL, state TEXT NOT NULL, payload TEXT NOT NULL)");db.execSQL("CREATE INDEX items_job_state ON items(job,state)");}
    public void onUpgrade(SQLiteDatabase db,int old,int version){throw new IllegalStateException("Unexpected journal schema");}
    long create(String kind,String summary,List<Item> items)throws Exception{SQLiteDatabase db=getWritableDatabase();db.beginTransaction();try{ContentValues v=new ContentValues();v.put("created",System.currentTimeMillis());v.put("kind",kind);v.put("summary",summary);long job=db.insertOrThrow("jobs",null,v);for(Item item:items){item.job=job;v=new ContentValues();v.put("job",job);v.put("state",item.state);v.put("payload",encode(item).toString());item.row=db.insertOrThrow("items",null,v);}db.setTransactionSuccessful();return job;}finally{db.endTransaction();}}
    void save(Item item,String state,String note,FolderMovePolicy.Snapshot actual)throws Exception{item.state=state;item.note=note;if(actual!=null)item.after=actual;ContentValues v=new ContentValues();v.put("state",state);v.put("payload",encode(item).toString());if(getWritableDatabase().update("items",v,"id=?",new String[]{""+item.row})!=1)throw new IllegalStateException("Journal row missing");}
    void restored(long row){ContentValues v=new ContentValues();v.put("state","RESTORED");getWritableDatabase().update("items",v,"id=?",new String[]{""+row});}
    static final class Job {long id,created;String kind;}
    List<Job> jobs(){ArrayList<Job> out=new ArrayList<>();try(Cursor c=getReadableDatabase().rawQuery("SELECT id,created,kind FROM jobs ORDER BY id DESC",null)){while(c.moveToNext()){Job j=new Job();j.id=c.getLong(0);j.created=c.getLong(1);j.kind=c.getString(2);out.add(j);}}return out;}
    long latest(){try(Cursor c=getReadableDatabase().rawQuery("SELECT MAX(id) FROM jobs",null)){return c.moveToFirst()?c.getLong(0):0;}}
    long latestMovable(){try(Cursor c=getReadableDatabase().rawQuery("SELECT MAX(jobs.id) FROM jobs INNER JOIN items ON jobs.id=items.job WHERE jobs.kind='MOVE' AND items.state='MOVED'",null)){return c.moveToFirst()?c.getLong(0):0;}}
    String kind(long job){try(Cursor c=getReadableDatabase().rawQuery("SELECT kind FROM jobs WHERE id=?",new String[]{""+job})){return c.moveToFirst()?c.getString(0):"";}}
    List<Item> items(long job)throws Exception{ArrayList<Item> out=new ArrayList<>();try(Cursor c=getReadableDatabase().rawQuery("SELECT id,state,payload FROM items WHERE job=? ORDER BY id",new String[]{""+job})){while(c.moveToNext()){Item i=decode(new JSONObject(c.getString(2)));i.row=c.getLong(0);i.job=job;i.state=c.getString(1);out.add(i);}}return out;}
    static JSONObject snap(FolderMovePolicy.Snapshot s)throws Exception{if(s==null)return null;return new JSONObject().put("id",s.id).put("size",s.size).put("date",s.date).put("generation",s.generation).put("uri",s.uri).put("path",s.path).put("name",s.name).put("mime",s.mime).put("motion",s.motion);}
    static FolderMovePolicy.Snapshot snap(JSONObject j)throws Exception{if(j==null)return null;FolderMovePolicy.Snapshot s=new FolderMovePolicy.Snapshot();s.id=j.getLong("id");s.size=j.getLong("size");s.date=j.getLong("date");s.generation=j.getLong("generation");s.uri=j.getString("uri");s.path=j.getString("path");s.name=j.getString("name");s.mime=j.getString("mime");s.motion=j.getInt("motion");return s;}
    static JSONObject encode(Item i)throws Exception{return new JSONObject().put("label",i.label).put("target",i.target).put("targetName",i.targetName).put("sourceRow",i.sourceRow).put("before",snap(i.before)).put("after",snap(i.after)).put("note",i.note);}
    static Item decode(JSONObject j)throws Exception{Item i=new Item();i.label=j.getString("label");i.target=j.getString("target");i.targetName=j.getString("targetName");i.sourceRow=j.optLong("sourceRow",0);i.before=snap(j.getJSONObject("before"));i.after=snap(j.optJSONObject("after"));i.note=j.optString("note","");return i;}
}
