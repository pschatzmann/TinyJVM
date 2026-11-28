package java.lang;

// Java 7: resources closed by try-with-resources.
public interface AutoCloseable {
    void close() throws Exception;
}
