package org.apache.harmony.luni.internal.net.www.protocol.https;

import java.io.IOException;
import java.net.URL;
import java.net.URLConnection;
import java.net.URLStreamHandler;

// HTTP protocol handler: URL parsing with the HTTP default port. Connections
// are not available yet.
public class Handler extends URLStreamHandler {
    public Handler() {}

    protected URLConnection openConnection(URL u) throws IOException {
        return new URLConnection(u) {};
    }

    protected int getDefaultPort() {
        return 443;
    }
}
