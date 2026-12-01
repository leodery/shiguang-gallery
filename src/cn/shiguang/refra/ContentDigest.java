package cn.shiguang.refra;
import java.io.*;
import java.security.*;
public final class ContentDigest {
    public interface Cancelled {boolean get();}
    /** Streams complete original bytes; caller owns and closes stream. */
    public static String sha256(InputStream in,Cancelled cancelled)throws IOException{
        if(in==null)throw new IOException("unreadable");
        try{MessageDigest md=MessageDigest.getInstance("SHA-256");byte[] b=new byte[65536];int n;while((n=in.read(b))!=-1){if(cancelled.get())throw new InterruptedIOException("cancelled");md.update(b,0,n);}StringBuilder out=new StringBuilder();for(byte x:md.digest())out.append(String.format(java.util.Locale.ROOT,"%02x",x&255));return out.toString();}catch(NoSuchAlgorithmException e){throw new IOException(e);}
    }
}
