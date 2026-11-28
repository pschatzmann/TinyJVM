package java.lang;

/**
 * Thrown when a thread is interrupted while it waits, sleeps or joins another thread.
 */
public class InterruptedException extends Exception {
    public InterruptedException() { super(); }
    public InterruptedException(String message) { super(message); }
}
