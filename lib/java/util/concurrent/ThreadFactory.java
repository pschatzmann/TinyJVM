package java.util.concurrent;

// Creates the threads of an executor (java.util.concurrent.ThreadFactory).
public interface ThreadFactory {
    Thread newThread(Runnable r);
}
