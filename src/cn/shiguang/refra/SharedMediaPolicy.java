package cn.shiguang.refra;

import java.net.URI;
import java.util.regex.*;
/** Never infer original file identity from filenames, sizes or similar pixels. */
public final class SharedMediaPolicy {
    public static long directImageId(String value){try{URI uri=new URI(value);if(!"content".equals(uri.getScheme())||!"media".equals(uri.getHost())||uri.getUserInfo()!=null||uri.getPort()!=-1||uri.getQuery()!=null||uri.getFragment()!=null)return -1;Matcher m=Pattern.compile("/[^/]+/images/media/([0-9]+)").matcher(uri.getPath());if(!m.matches())return -1;long id=Long.parseLong(m.group(1));return id>0?id:-1;}catch(Exception e){return -1;}}
}
