package vn.goalazo.security;

import java.security.*;
import java.util.*;
import javax.crypto.SecretKeyFactory;
import javax.crypto.spec.PBEKeySpec;

/** Versioned password hash, never store or log a plaintext password. */
public final class PasswordHash {
    private static final int ITERATIONS=600_000;
    private static final SecureRandom RANDOM=new SecureRandom();
    private PasswordHash(){}
    public static boolean acceptable(String p){return p!=null && p.length()>=12 && p.length()<=128 && !p.isBlank();}
    public static String hash(String password){
        if(!acceptable(password))throw new IllegalArgumentException("Mật khẩu phải có 12–128 ký tự.");
        byte[] salt=new byte[16];RANDOM.nextBytes(salt);
        byte[] result=derive(password,salt,ITERATIONS);
        try{return "pbkdf2-sha256$"+ITERATIONS+"$"+Base64.getUrlEncoder().withoutPadding().encodeToString(salt)+"$"+Base64.getUrlEncoder().withoutPadding().encodeToString(result);}
        finally{Arrays.fill(result,(byte)0);}
    }
    public static boolean verify(String password,String encoded){
        if(password==null||password.length()>128)return false;
        boolean valid=true;int rounds=ITERATIONS;byte[] salt,expected;
        try{
            String[] parts=encoded==null?new String[0]:encoded.split("\\$",-1);
            if(parts.length!=4||!"pbkdf2-sha256".equals(parts[0]))throw new IllegalArgumentException();
            rounds=Integer.parseInt(parts[1]);
            if(rounds<ITERATIONS||rounds>1_200_000)throw new IllegalArgumentException();
            salt=Base64.getUrlDecoder().decode(parts[2]);expected=Base64.getUrlDecoder().decode(parts[3]);
            if(salt.length!=16||expected.length!=32)throw new IllegalArgumentException();
        }catch(IllegalArgumentException e){valid=false;rounds=ITERATIONS;salt=new byte[16];expected=new byte[32];}
        byte[] result=derive(password,salt,rounds);
        try{return MessageDigest.isEqual(expected,result)&&valid;}
        finally{Arrays.fill(result,(byte)0);}
    }
    public static String stamp(String hash){
        try{return Base64.getUrlEncoder().withoutPadding().encodeToString(MessageDigest.getInstance("SHA-256").digest(hash.getBytes(java.nio.charset.StandardCharsets.UTF_8)));}
        catch(NoSuchAlgorithmException e){throw new IllegalStateException(e);}
    }
    private static byte[] derive(String password,byte[] salt,int rounds){
        char[] chars=password.toCharArray();PBEKeySpec spec=new PBEKeySpec(chars,salt,rounds,256);
        try{return SecretKeyFactory.getInstance("PBKDF2WithHmacSHA256").generateSecret(spec).getEncoded();}
        catch(GeneralSecurityException e){throw new IllegalStateException(e);}
        finally{spec.clearPassword();Arrays.fill(chars,'\0');}
    }
}
