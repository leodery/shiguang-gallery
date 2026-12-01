package cn.shiguang.refra;
/** Personal subclasses are user supplied, not inferred identity from CLIP prompts. */
public final class PeopleCategories {
    public static final String ROOT="人物";
    public static final String[] CHILDREN={"人物/我自己","人物/朋友","人物/家人","人物/我们的合照"};
    public static String canonical(String label){if(label.equals("人物/我的朋友")||label.equals("我的朋友")||label.equals("朋友"))return "人物/朋友";if(label.equals("人物/我的家人")||label.equals("我的家人")||label.equals("家人"))return "人物/家人";return label;}
    public static boolean isChild(String label){for(String child:CHILDREN)if(child.equals(label))return true;return false;}
    public static boolean belongs(String label){return ROOT.equals(label)||isChild(label);}
    public static boolean matches(String filter,String label){return ROOT.equals(filter)?belongs(label):filter.equals(label);}
}
