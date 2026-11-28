package java.net;

import java.io.IOException;
import java.util.ArrayList;
import java.util.List;

// Chooses the proxies of a URI (java.net.ProxySelector). The default selector gives no proxies.
/**
 * Chooses the proxies to use for a connection.
 */
public abstract class ProxySelector {
    private static ProxySelector defaultSelector;

    protected ProxySelector() {
    }

    public static synchronized ProxySelector getDefault() {
        return defaultSelector;
    }

    public static synchronized void setDefault(ProxySelector ps) {
        defaultSelector = ps;
    }

    public abstract List<Proxy> select(URI uri);

    public abstract void connectFailed(URI uri, SocketAddress sa, IOException ioe);

    static List<Proxy> noProxy() {
        List<Proxy> list = new ArrayList<Proxy>();
        list.add(Proxy.NO_PROXY);
        return list;
    }
}
