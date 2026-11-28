import org.apache.commons.codec.binary.Base64;
import org.apache.commons.codec.binary.Hex;
import org.apache.commons.codec.binary.StringUtils;

public class CodecTest {
    public static void main(String[] args) throws Exception {
        System.out.println(Base64.encodeBase64String("Hello, TinyJVM!".getBytes("UTF-8")));
        System.out.println(StringUtils.newStringUtf8(Base64.decodeBase64("SGVsbG8sIFRpbnlKVk0h")));
        System.out.println(Base64.encodeBase64URLSafeString(new byte[] {(byte) 0xfb, (byte) 0xff, 0x01}));
        System.out.println(Base64.isBase64("abc$") + " " + Base64.isBase64("YWJj"));
        byte[] big = new byte[100];
        for (int i = 0; i < big.length; i++) big[i] = (byte) (i * 7);
        String enc = Base64.encodeBase64String(big);
        System.out.println(enc.length() + " " + Base64.decodeBase64(enc).length);
        System.out.println(Hex.encodeHexString(new byte[] {0x00, 0x7f, (byte) 0x80, (byte) 0xff}));
        System.out.println(new String(Hex.decodeHex("48656c6c6f".toCharArray()), "UTF-8"));
        try {
            Hex.decodeHex("zz".toCharArray());
        } catch (org.apache.commons.codec.DecoderException e) {
            System.out.println("bad hex: " + e.getClass().getSimpleName());
        }
    }
}
