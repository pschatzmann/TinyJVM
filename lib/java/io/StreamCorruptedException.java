package java.io;

public class StreamCorruptedException extends IOException {
    public StreamCorruptedException() { super(); }
    public StreamCorruptedException(String message) { super(message); }
}
