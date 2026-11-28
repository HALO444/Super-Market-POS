import java.security.MessageDigest;
import java.security.SecureRandom;
import java.util.Base64;
import javax.crypto.SecretKeyFactory;
import javax.crypto.spec.PBEKeySpec;

public class PasswordHash {

    private static final int ITERATIONS = 600_000;
    private static final int KEY_LENGTH = 256; // bits (32 bytes)

    public static void main(String[] args) throws Exception {
        String originalPassword = "judy@12";

        // 1. Hash the SAME password twice to see the random salt in action
//        long start = System.currentTimeMillis();
        String savedHash1 = hashPassword(originalPassword);
//        long end = System.currentTimeMillis();

//        String savedHash2 = hashPassword(originalPassword);

        System.out.println("Hash 1 (salt:hash): " + savedHash1);
//        System.out.println("Hash 2 (salt:hash): " + savedHash2);
//        System.out.println("Time taken for 600k rounds: " + (end - start) + " ms\n");

        // 2. Test verification against Hash 1
//        System.out.println("Check 'mypassword123' (exact)  : " + verifyPassword("mypassword123", savedHash1));
//        System.out.println("Check 'Mypassword123' (capital): " + verifyPassword("Mypassword123", savedHash1));
//        System.out.println("Check 'wrongpass'              : " + verifyPassword("wrongpass", savedHash1));
    }

    // REGISTRATION STEP: generates random salt + computes hash
    public static String hashPassword(String password) throws Exception {
        // Class 1: OS-level secure random bytes for the salt
        byte[] salt = new byte[16];
        new SecureRandom().nextBytes(salt);

        byte[] hash = runPBKDF2(password.toCharArray(), salt);

        // Class 4: Convert raw binary bytes to safe Base64 text
        String saltText = Base64.getEncoder().encodeToString(salt);
        String hashText = Base64.getEncoder().encodeToString(hash);

        return saltText + ":" + hashText;
    }

    // LOGIN STEP: extracts saved salt, re-hashes input, compares in constant time
    public static boolean verifyPassword(String typedPassword, String storedValue) throws Exception {
        String[] parts = storedValue.split(":");

        // Decode Base64 text back into raw binary bytes
        byte[] savedSalt = Base64.getDecoder().decode(parts[0]);
        byte[] savedHash = Base64.getDecoder().decode(parts[1]);

        // Re-run the exact same math using the saved salt
        byte[] typedHash = runPBKDF2(typedPassword.toCharArray(), savedSalt);

        // Class 5: Constant-time byte-by-byte comparison
        return MessageDigest.isEqual(savedHash, typedHash);
    }

    // CORE ENGINE: runs the 600,000 HMAC-SHA256 iterations
    private static byte[] runPBKDF2(char[] password, byte[] salt) throws Exception {
        // Class 2: Pack inputs into the specification object
        PBEKeySpec spec = new PBEKeySpec(password, salt, ITERATIONS, KEY_LENGTH);
        try {
            // Class 3: Load Java's PBKDF2-HMAC-SHA256 engine and execute
            SecretKeyFactory factory = SecretKeyFactory.getInstance("PBKDF2WithHmacSHA256");
            return factory.generateSecret(spec).getEncoded();
        } finally {
            // Wipe the password characters from RAM immediately
            spec.clearPassword();
        }
    }
}