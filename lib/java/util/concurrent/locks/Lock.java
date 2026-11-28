package java.util.concurrent.locks;

import java.util.concurrent.TimeUnit;

// A lock (java.util.concurrent.locks.Lock).
/**
 * A lock for controlling access by multiple threads.
 */
public interface Lock {
    void lock();

    void lockInterruptibly() throws InterruptedException;

    boolean tryLock();

    boolean tryLock(long time, TimeUnit unit) throws InterruptedException;

    void unlock();

    Condition newCondition();
}
