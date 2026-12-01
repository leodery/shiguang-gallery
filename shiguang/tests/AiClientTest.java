package cn.shiguang.album;
import org.json.*;
import java.io.*;
import java.util.*;
public class AiClientTest {
    static int checks=0;
    static void check(boolean ok,String message){checks++;if(!ok)throw new AssertionError(message);}
    interface Throwing {void run()throws Exception;}
    static void rejects(Throwing task,String message)throws Exception{try{task.run();throw new AssertionError(message);}catch(IllegalArgumentException|AiClient.ApiError expected){checks++;}}
    static class Fake implements AiClient.Transport {
        String response,url,key;JSONObject body;int timeout,posts=0,downloads=0;byte[] image={1,2,3};IOException failure;
        public String post(String url,String key,String body,int timeout)throws IOException{posts++;this.url=url;this.key=key;this.body=new JSONObject(body);this.timeout=timeout;if(failure!=null)throw failure;return response;}
        public byte[] download(String url){downloads++;return image;}
    }
    public static void main(String[] args)throws Exception{
        check(AiClient.validateBase(AiClient.DEFAULT_BASE+"/").equals(AiClient.DEFAULT_BASE),"base normalization");
        check(AiClient.validateBase("https://test-space.cn-beijing.maas.aliyuncs.com/compatible-mode/v1").contains("test-space"),"workspace base");
        rejects(()->AiClient.validateBase("http://dashscope.aliyuncs.com/compatible-mode/v1"),"HTTP rejected");
        rejects(()->AiClient.validateBase("https://dashscope.aliyuncs.com.evil.test/compatible-mode/v1"),"spoof rejected");
        rejects(()->AiClient.validateBase("https://fake@dashscope.aliyuncs.com/compatible-mode/v1"),"userinfo rejected");
        rejects(()->AiClient.validateBase(AiClient.DEFAULT_BASE+"?key=hello"),"query rejected");
        Fake f=new Fake();AiClient c=new AiClient(AiClient.DEFAULT_BASE,"test-not-a-real-key",AiClient.VISION_MODEL,AiClient.EDIT_MODEL,f);
        f.response="{\"choices\":[{\"message\":{\"content\":\"{\\\"category\\\":\\\"风景\\\",\\\"confidence\\\":0.95}\"},\"finish_reason\":\"stop\"}]}";
        check(c.classify(new byte[]{1}).category.equals("风景"),"valid classification");
        check(f.url.endsWith("/chat/completions")&&!f.body.getBoolean("stream"),"vision endpoint nonstream");
        check(f.body.getJSONArray("messages").getJSONObject(0).getJSONArray("content").getJSONObject(1).getJSONObject("image_url").getString("url").equals("data:image/jpeg;base64,AQ=="),"base64 JPEG upload");
        check(!f.body.toString().contains("test-not-a-real-key"),"key absent from payload");
        f.response=f.response.replace("0.95","0.25");check(c.classify(new byte[]{1}).category.equals("不确定"),"low confidence uncertain");
        f.response=f.response.replace("风景","未知标签");rejects(()->c.classify(new byte[]{1}),"invalid category fails closed");
        f.response="{\"choices\":[{\"message\":{\"content\":\"{}\"},\"finish_reason\":\"length\"}]}";rejects(()->c.classify(new byte[]{1}),"truncated response rejected");
        f.response="{\"error\":{\"message\":\"no permission\"}}";rejects(()->c.classify(new byte[]{1}),"HTTP200 error object rejected");
        f.response="{\"data\":[{\"url\":\"https://dashscope-result-sz.oss-cn-shenzhen.aliyuncs.com/test.png?Expires=1\"}]}";
        check(Arrays.equals(c.edit(new byte[]{1},"自然调亮"),f.image),"downloaded actual image bytes");
        check(f.url.endsWith("/images/generations")&&f.body.getInt("n")==1&&f.body.has("image")&&!f.body.getBoolean("prompt_extend"),"edit request uses source and single output");
        check(f.timeout==600000&&f.downloads==1,"generation timeout and one download");
        rejects(()->c.edit(new byte[]{1}," "),"empty prompt rejected");
        f.response="{\"data\":[{\"url\":\"https://evil.test/image.png\"}]}";rejects(()->c.edit(new byte[]{1},"调亮"),"untrusted result host rejected");
        f.response="{\"data\":[{\"b64_json\":\"AQID\"}]}";check(Arrays.equals(c.edit(new byte[]{1},"调亮"),new byte[]{1,2,3}),"base64 output supported");
        f.failure=new AiClient.ApiError(429,AiClient.errorMessage(429));int before=f.posts;rejects(()->c.classify(new byte[]{1}),"rate limit surfaced");check(f.posts==before+1,"no paid automatic retries");
        check(!AiClient.errorMessage(401).contains("test-not-a-real-key"),"sanitized authentication failure");
        System.out.println("PASS: "+checks+" API adapter contract checks (mock transport, not live provider)");
    }
}
