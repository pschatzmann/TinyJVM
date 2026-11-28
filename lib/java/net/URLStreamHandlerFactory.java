package java.net;

/**
 * Creates the stream handlers for URL protocols.
 */
public interface URLStreamHandlerFactory {
    URLStreamHandler createURLStreamHandler(String protocol);
}
