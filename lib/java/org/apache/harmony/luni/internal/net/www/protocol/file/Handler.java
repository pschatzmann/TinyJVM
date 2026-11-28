package org.apache.harmony.luni.internal.net.www.protocol.file;

import java.io.IOException;
import java.net.URL;
import java.net.URLConnection;
import java.net.URLStreamHandler;

// file: protocol handler. File access is not available yet.
public class Handler extends URLStreamHandler {
    public Handler() {}

    protected URLConnection openConnection(URL u) throws IOException {
        return new URLConnection(u) {};
    }
}
