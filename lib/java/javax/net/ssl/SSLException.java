package javax.net.ssl;

import java.io.IOException;

// TLS is not supported by TinyJVM; the type exists so that code referring to it links.
public class SSLException extends IOException {
    public SSLException(String reason) {
        super(reason);
    }

    public SSLException(String reason, Throwable cause) {
        super(reason);
        initCause(cause);
    }

    public SSLException(Throwable cause) {
        super();
        initCause(cause);
    }
}
