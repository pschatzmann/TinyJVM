package java.net;

import java.io.IOException;
import java.io.InputStream;

// Network connections are not available yet; see openConnection in URL.
/**
 * The base class of connections to a resource named by a URL.
 */
public abstract class URLConnection {
    protected URL url;

    protected URLConnection(URL url) {
        this.url = url;
    }

    public URL getURL() {
        return url;
    }

    public Object getContent() throws IOException {
        throw new IOException("network connections are not supported: " + url);
    }

    public Object getContent(Class<?>[] types) throws IOException {
        throw new IOException("network connections are not supported: " + url);
    }

    public InputStream getInputStream() throws IOException {
        throw new IOException("network connections are not supported: " + url);
    }

    public void setUseCaches(boolean usecaches) {
    }

    public boolean getUseCaches() {
        return false;
    }
}
