import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import org.apache.commons.codec.binary.Base32;
import org.apache.commons.codec.binary.Base64InputStream;
import org.apache.commons.codec.binary.Base64OutputStream;
import org.apache.commons.codec.binary.Hex;
import org.apache.commons.codec.binary.StringUtils;
import org.apache.commons.codec.digest.DigestUtils;
import org.apache.commons.codec.digest.HmacUtils;
import org.apache.commons.codec.digest.MessageDigestAlgorithms;
import org.apache.commons.codec.language.Caverphone2;
import org.apache.commons.codec.language.DoubleMetaphone;
import org.apache.commons.codec.language.Metaphone;
import org.apache.commons.codec.language.Soundex;
import org.apache.commons.codec.net.BCodec;
import org.apache.commons.codec.net.QCodec;
import org.apache.commons.codec.net.URLCodec;

// commons-codec beyond Base64 and Hex: digests, HMAC, Base32, streaming Base64, the MIME and URL codecs, and the
// phonetic encoders.
public class CodecFullTest {
    public static void main(String[] args) throws Exception {
        byte[] data = StringUtils.getBytesUtf8("The quick brown fox");
        System.out.println("md5 " + DigestUtils.md5Hex(data));
        System.out.println("sha1 " + DigestUtils.sha1Hex(data));
        System.out.println("sha256 " + DigestUtils.sha256Hex(data));
        System.out.println("sha512 " + DigestUtils.sha512Hex("abc"));
        System.out.println("md5 of empty " + DigestUtils.md5Hex(""));
        System.out.println("hmac " + HmacUtils.hmacSha256Hex("key", "message"));
        System.out.println("digest algorithms " + MessageDigestAlgorithms.SHA_256);

        Base32 base32 = new Base32();
        String b32 = base32.encodeToString(StringUtils.getBytesUtf8("foobar"));
        System.out.println("base32 " + b32 + " " + StringUtils.newStringUtf8(base32.decode(b32)));

        ByteArrayOutputStream encoded = new ByteArrayOutputStream();
        Base64OutputStream out = new Base64OutputStream(encoded, true, 16, null);
        out.write(StringUtils.getBytesUtf8("streamed base64 content that spans several lines of output"));
        out.close();
        System.out.print(StringUtils.newStringUtf8(encoded.toByteArray()));
        InputStream in = new Base64InputStream(new ByteArrayInputStream(encoded.toByteArray()));
        ByteArrayOutputStream decoded = new ByteArrayOutputStream();
        int c;
        while ((c = in.read()) != -1) decoded.write(c);
        System.out.println("decoded " + StringUtils.newStringUtf8(decoded.toByteArray()));

        System.out.println("hex " + new String(Hex.encodeHex(new byte[] {1, 2, (byte) 0xab}, false)));

        URLCodec url = new URLCodec();
        System.out.println("url " + url.encode("a b&c=d/é", "UTF-8") + " " + url.decode("a+b%26c"));
        QCodec q = new QCodec();
        System.out.println("q " + q.encode("café au lait"));
        System.out.println("q decoded " + q.decode("=?UTF-8?Q?caf=C3=A9?="));
        BCodec b = new BCodec();
        System.out.println("b " + b.encode("naïve"));

        Soundex soundex = new Soundex();
        System.out.println("soundex " + soundex.encode("Robert") + " " + soundex.encode("Rupert") + " " + soundex.encode("Tymczak"));
        Metaphone metaphone = new Metaphone();
        System.out.println("metaphone " + metaphone.metaphone("Thompson") + " " + metaphone.metaphone("knight"));
        DoubleMetaphone dm = new DoubleMetaphone();
        System.out.println("double metaphone " + dm.doubleMetaphone("Schmidt") + " " + dm.doubleMetaphone("Smith"));
        Caverphone2 cav = new Caverphone2();
        System.out.println("caverphone " + cav.encode("Peter") + " " + cav.encode("Stevenson"));
    }
}
