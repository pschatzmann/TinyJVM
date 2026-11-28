package java.lang;

import java.io.ByteArrayInputStream;
import java.io.FileNotFoundException;
import java.io.IOException;
import java.io.InputStream;
import java.net.URL;
import java.net.URLConnection;
import java.net.URLStreamHandler;

// The protocol of the URLs that ClassLoader returns for resources. The host of such a URL is the index of
// the match (see ResourceNative), the path is the resource name.
final class ResourceHandler extends URLStreamHandler {
    static final String PROTOCOL = "tinyjvm";

    protected URLConnection openConnection(URL u) throws IOException {
        return new ResourceConnection(u);
    }
}

final class ResourceConnection extends URLConnection {
    ResourceConnection(URL url) {
        super(url);
    }

    public void connect() throws IOException {
    }

    public InputStream getInputStream() throws IOException {
        int index = Integer.parseInt(url.getHost());
        byte[] bytes = ResourceNative.read(ClassLoader.resourceName(url.getPath()), index);
        if (bytes == null) {
            throw new FileNotFoundException(url.toString());
        }
        return new ByteArrayInputStream(bytes);
    }
}
