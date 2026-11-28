package java.nio.file.attribute;

// An attribute given when a file is created (java.nio.file.attribute.FileAttribute).
public interface FileAttribute<T> {
    String name();

    T value();
}
