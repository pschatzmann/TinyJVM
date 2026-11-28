package java.util.concurrent.locks;

import java.util.concurrent.TimeUnit;

// A read-write lock (java.util.concurrent.locks.ReentrantReadWriteLock), on the monitor of the lock object:
// any number of readers hold it together, a writer holds it alone, and the writer may take it again. The
// conditions are not provided.
/**
 * A read-write lock that lets many readers or one writer hold it.
 */
public class ReentrantReadWriteLock implements ReadWriteLock {
    private int readers;
    private Thread writer;
    private int writeHolds;
    private final ReadLock readLock = new ReadLock();
    private final WriteLock writeLock = new WriteLock();

    public ReentrantReadWriteLock() {
    }

    public ReentrantReadWriteLock(boolean fair) {
    }

    public Lock readLock() {
        return readLock;
    }

    public Lock writeLock() {
        return writeLock;
    }

    public synchronized int getReadLockCount() {
        return readers;
    }

    public synchronized boolean isWriteLocked() {
        return writer != null;
    }

    private final class ReadLock implements Lock {
        public void lock() {
            synchronized (ReentrantReadWriteLock.this) {
                while (writer != null && writer != Thread.currentThread()) waitQuietly();
                readers++;
            }
        }

        public void lockInterruptibly() throws InterruptedException {
            synchronized (ReentrantReadWriteLock.this) {
                while (writer != null && writer != Thread.currentThread()) ReentrantReadWriteLock.this.wait();
                readers++;
            }
        }

        public boolean tryLock() {
            synchronized (ReentrantReadWriteLock.this) {
                if (writer != null && writer != Thread.currentThread()) return false;
                readers++;
                return true;
            }
        }

        public boolean tryLock(long time, TimeUnit unit) throws InterruptedException {
            long deadline = System.currentTimeMillis() + unit.toMillis(time);
            synchronized (ReentrantReadWriteLock.this) {
                while (writer != null && writer != Thread.currentThread()) {
                    long left = deadline - System.currentTimeMillis();
                    if (left <= 0) return false;
                    ReentrantReadWriteLock.this.wait(left);
                }
                readers++;
                return true;
            }
        }

        public void unlock() {
            synchronized (ReentrantReadWriteLock.this) {
                if (readers <= 0) throw new IllegalMonitorStateException();
                readers--;
                ReentrantReadWriteLock.this.notifyAll();
            }
        }

        public Condition newCondition() {
            throw new UnsupportedOperationException("conditions of a read lock are not provided");
        }
    }

    private final class WriteLock implements Lock {
        public void lock() {
            synchronized (ReentrantReadWriteLock.this) {
                Thread me = Thread.currentThread();
                while ((writer != null && writer != me) || readers > 0) waitQuietly();
                writer = me;
                writeHolds++;
            }
        }

        public void lockInterruptibly() throws InterruptedException {
            synchronized (ReentrantReadWriteLock.this) {
                Thread me = Thread.currentThread();
                while ((writer != null && writer != me) || readers > 0) ReentrantReadWriteLock.this.wait();
                writer = me;
                writeHolds++;
            }
        }

        public boolean tryLock() {
            synchronized (ReentrantReadWriteLock.this) {
                Thread me = Thread.currentThread();
                if ((writer != null && writer != me) || readers > 0) return false;
                writer = me;
                writeHolds++;
                return true;
            }
        }

        public boolean tryLock(long time, TimeUnit unit) throws InterruptedException {
            long deadline = System.currentTimeMillis() + unit.toMillis(time);
            synchronized (ReentrantReadWriteLock.this) {
                Thread me = Thread.currentThread();
                while ((writer != null && writer != me) || readers > 0) {
                    long left = deadline - System.currentTimeMillis();
                    if (left <= 0) return false;
                    ReentrantReadWriteLock.this.wait(left);
                }
                writer = me;
                writeHolds++;
                return true;
            }
        }

        public void unlock() {
            synchronized (ReentrantReadWriteLock.this) {
                if (writer != Thread.currentThread()) throw new IllegalMonitorStateException();
                if (--writeHolds == 0) {
                    writer = null;
                    ReentrantReadWriteLock.this.notifyAll();
                }
            }
        }

        public Condition newCondition() {
            throw new UnsupportedOperationException("conditions of a write lock are not provided");
        }
    }

    // Waits for a change of the lock state; an interrupt only ends the wait (lock() does not stop for it).
    private void waitQuietly() {
        try {
            wait();
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        }
    }
}
