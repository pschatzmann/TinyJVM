import java.security.NoSuchAlgorithmException;
import java.security.SecureRandom;

public class SecureRandomTest {
    public static void main(String[] args) throws Exception {
        SecureRandom a = new SecureRandom();
        SecureRandom b = new SecureRandom(new byte[] {1, 2, 3});
        byte[] x = new byte[32];
        byte[] y = new byte[32];
        a.nextBytes(x);
        b.nextBytes(y);
        System.out.println("bytes differ " + !java.util.Arrays.equals(x, y));
        System.out.println("bytes not all zero " + hasNonZero(x));
        System.out.println("length " + a.generateSeed(16).length);
        int ints = 0;
        for (int i = 0; i < 100; i++) ints ^= a.nextInt();
        System.out.println("ints vary " + (ints != 0 || a.nextInt() != a.nextInt()));
        int bounded = a.nextInt(10);
        System.out.println("bounded in range " + (bounded >= 0 && bounded < 10));
        System.out.println("NativePRNG " + SecureRandom.getInstance("NativePRNG").getAlgorithm());
        try {
            SecureRandom.getInstance("NoSuchGenerator");
            System.out.println("SHA1PRNG accepted");
        } catch (NoSuchAlgorithmException e) {
            System.out.println("SHA1PRNG refused");
        }
    }

    static boolean hasNonZero(byte[] bytes) {
        for (byte v : bytes) if (v != 0) return true;
        return false;
    }
}
