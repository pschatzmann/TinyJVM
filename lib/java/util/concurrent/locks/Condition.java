package java.util.concurrent.locks;

import java.util.concurrent.TimeUnit;

// A condition of a lock (java.util.concurrent.locks.Condition).
/**
 * A condition that a thread can wait on while it holds a lock.
 */
public interface Condition {
    void await() throws InterruptedException;

    boolean await(long time, TimeUnit unit) throws InterruptedException;

    void signal();

    void signalAll();
}
