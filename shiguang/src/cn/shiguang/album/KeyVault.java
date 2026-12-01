package cn.shiguang.album;

import android.content.Context;
import android.security.keystore.*;
import java.security.KeyStore;
import java.util.Base64;
import javax.crypto.*;
import javax.crypto.spec.GCMParameterSpec;

/** Only an explicit remember choice stores encrypted credentials. Keystore key is non-exportable. */
final class KeyVault {
    private static final String ALIAS="shiguang-api-key-v1";
    private final Context context;
    KeyVault(Context c){context=c;}
    private javax.crypto.SecretKey key()throws Exception{KeyStore ks=KeyStore.getInstance("AndroidKeyStore");ks.load(null);if(!ks.containsAlias(ALIAS)){KeyGenerator g=KeyGenerator.getInstance(KeyProperties.KEY_ALGORITHM_AES,"AndroidKeyStore");g.init(new KeyGenParameterSpec.Builder(ALIAS,KeyProperties.PURPOSE_ENCRYPT|KeyProperties.PURPOSE_DECRYPT).setBlockModes(KeyProperties.BLOCK_MODE_GCM).setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE).build());g.generateKey();}return (javax.crypto.SecretKey)ks.getKey(ALIAS,null);}
    void save(String value)throws Exception{Cipher cipher=Cipher.getInstance("AES/GCM/NoPadding");cipher.init(Cipher.ENCRYPT_MODE,key());String iv=Base64.getEncoder().encodeToString(cipher.getIV()),data=Base64.getEncoder().encodeToString(cipher.doFinal(value.getBytes(java.nio.charset.StandardCharsets.UTF_8)));if(!context.getSharedPreferences("vault",0).edit().putString("iv",iv).putString("data",data).commit())throw new java.io.IOException("密钥保存失败");}
    String load()throws Exception{android.content.SharedPreferences p=context.getSharedPreferences("vault",0);String data=p.getString("data","");if(data.isEmpty())return "";Cipher cipher=Cipher.getInstance("AES/GCM/NoPadding");cipher.init(Cipher.DECRYPT_MODE,key(),new GCMParameterSpec(128,Base64.getDecoder().decode(p.getString("iv",""))));return new String(cipher.doFinal(Base64.getDecoder().decode(data)),java.nio.charset.StandardCharsets.UTF_8);}
    boolean remembered(){return context.getSharedPreferences("vault",0).contains("data");}
    void clear(){context.getSharedPreferences("vault",0).edit().clear().commit();}
}
