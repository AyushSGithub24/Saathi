package in.saathi.voice;
import android.security.keystore.*;
import android.util.Base64;
import java.security.KeyStore;
import javax.crypto.*;
import javax.crypto.spec.GCMParameterSpec;
import java.nio.charset.StandardCharsets;

final class Vault {
 private static synchronized SecretKey key()throws Exception{
  KeyStore ks=KeyStore.getInstance("AndroidKeyStore");ks.load(null);
  if(ks.containsAlias("saathi.speech.v1"))return (SecretKey)ks.getKey("saathi.speech.v1",null);
  KeyGenerator g=KeyGenerator.getInstance("AES","AndroidKeyStore");
  g.init(new KeyGenParameterSpec.Builder("saathi.speech.v1",KeyProperties.PURPOSE_ENCRYPT|KeyProperties.PURPOSE_DECRYPT)
    .setBlockModes("GCM").setEncryptionPaddings("NoPadding").build());
  return g.generateKey();
 }
 static String seal(String value)throws Exception{
  Cipher c=Cipher.getInstance("AES/GCM/NoPadding");c.init(Cipher.ENCRYPT_MODE,key());
  return Base64.encodeToString(c.getIV(),2)+"."+Base64.encodeToString(c.doFinal(value.getBytes(StandardCharsets.UTF_8)),2);
 }
 static String open(String value)throws Exception{
  String[] data=value.split("[.]");
  Cipher c=Cipher.getInstance("AES/GCM/NoPadding");
  c.init(Cipher.DECRYPT_MODE,key(),new GCMParameterSpec(128,Base64.decode(data[0],2)));
  return new String(c.doFinal(Base64.decode(data[1],2)),StandardCharsets.UTF_8);
 }
}

