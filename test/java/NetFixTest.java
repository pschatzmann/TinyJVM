import java.net.*;
import java.util.*;
import java.text.Normalizer;
import java.security.SecureRandom;

public class NetFixTest {
    static void attempt(String label, Runnable r) {
        try {
            r.run();
            System.out.println(label + " ok");
        } catch (RuntimeException e) {
            System.out.println(label + " " + e.getClass().getName());
        }
    }

    public static void main(String[] args) throws Exception {
        ServerSocket loopback = new ServerSocket(0, 5, InetAddress.getByName("127.0.0.1"));
        System.out.println("bound " + loopback.getInetAddress().getHostAddress() + " port>0 " + (loopback.getLocalPort() > 0));
        System.out.println("local " + loopback.getLocalSocketAddress().toString().startsWith("/127.0.0.1") + " " + loopback.getLocalSocketAddress().toString().startsWith("127.0.0.1"));
        loopback.close();
        ServerSocket wildcard = new ServerSocket(0);
        System.out.println("wildcard " + wildcard.getInetAddress().getHostAddress());
        wildcard.close();

        byte[] data = new byte[100];
        for (int i = 0; i < data.length; i++) data[i] = (byte) (i * 7);
        String mime = Base64.getMimeEncoder().encodeToString(data);
        System.out.println("mime lines " + mime.split("\r\n").length + " first " + mime.split("\r\n")[0].length());
        System.out.println("mime roundtrip " + Arrays.equals(Base64.getMimeDecoder().decode(mime), data));
        System.out.println("basic " + Base64.getEncoder().encodeToString("hello".getBytes()));
        System.out.println("mime dirty " + new String(Base64.getMimeDecoder().decode("aGVs\r\nbG8=")));
        attempt("basic dirty", new Runnable() { public void run() { Base64.getDecoder().decode("aGVs\r\nbG8="); } });

        System.out.println(Integer.decode("0x1F") + " " + Integer.decode("-#10") + " " + Integer.decode("010") + " " + Integer.decode("+7"));
        System.out.println(Long.decode("0XFFFFFFFF") + " " + Long.decode("-0") + " " + Long.decode("#7f"));
        attempt("decode bad", new Runnable() { public void run() { Integer.decode("0x"); } });
        attempt("decode sign", new Runnable() { public void run() { Long.decode("--1"); } });

        attempt("normalize ascii", new Runnable() { public void run() { System.out.println(Normalizer.normalize("abc", Normalizer.Form.NFC)); } });
    }
}
