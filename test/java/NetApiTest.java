import java.net.MalformedURLException;
import java.net.URI;
import java.net.URISyntaxException;
import java.net.URL;
import java.net.URLDecoder;
import java.net.URLEncoder;

public class NetApiTest {
    public static void main(String[] args) throws Exception {
        URI uri = new URI("http://user@example.com:8080/a/b/../c?x=1&y=two#frag");
        System.out.println(uri.getScheme() + " " + uri.getHost() + " " + uri.getPort() + " " + uri.getUserInfo());
        System.out.println(uri.getPath() + " " + uri.getQuery() + " " + uri.getRawQuery() + " " + uri.getFragment());
        System.out.println(uri.normalize());
        System.out.println(uri.resolve("../d/e.html"));
        System.out.println(URI.create("http://a.org/x/y/").relativize(URI.create("http://a.org/x/y/z/w")));
        System.out.println(new URI("mailto", "someone@example.com", null));
        System.out.println(new URI("http", "example.com", "/a b", "q=1", null).toASCIIString());
        System.out.println(uri.isAbsolute() + " " + new URI("rel/path").isAbsolute() + " " + uri.isOpaque());
        System.out.println(URI.create("urn:isbn:123").isOpaque() + " " + URI.create("urn:isbn:123").getSchemeSpecificPart());
        try {
            new URI("bad uri with spaces");
        } catch (URISyntaxException e) {
            System.out.println("syntax error at " + e.getIndex());
        }

        URL url = new URL("http://example.com:8080/docs/index.html?lang=en#top");
        System.out.println(url.getProtocol() + " " + url.getHost() + " " + url.getPort() + " " + url.getDefaultPort());
        System.out.println(url.getPath() + " " + url.getQuery() + " " + url.getRef() + " " + url.getFile());
        System.out.println(url.toExternalForm());
        System.out.println(new URL("https", "secure.example", "/p").toString());
        try {
            new URL("nosuchprotocol://x/y");
        } catch (MalformedURLException e) {
            System.out.println("unknown protocol");
        }

        String encoded = URLEncoder.encode("a b&c=d/é~", "UTF-8");
        System.out.println(encoded);
        System.out.println(URLDecoder.decode("a+b%26c%3Dd%2F%C3%A9", "UTF-8"));
        System.out.println(URLDecoder.decode(URLEncoder.encode("round trip: ok?", "UTF-8"), "UTF-8"));
    }
}
