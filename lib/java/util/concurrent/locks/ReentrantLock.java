package java.util.concurrent.locks;

import java.util.concurrent.TimeUnit;

// A lock that the thread holding it can take again (java.util.concurrent.locks.ReentrantLock). It is
// built on the monitor of the lock object: a thread that cannot take the lock waits on it.
/**
 * A lock that a thread can take again while it holds it.
 */
public class ReentrantLock implements Lock {
    private Thread owner;
    private int holds;

    public ReentrantLock() {
    }

    public ReentrantLock(boolean fair) {
    }

    public void lock() {
        Thread me = Thread.currentThread();
        synchronized (this) {
            while (owner != null && owner != me) {
                try {
                    wait();
                } catch (InterruptedException e) {
                    // the lock is taken regardless, as lock() does not stop for an interrupt
                }
            }
            owner = me;
            holds++;
        }
    }

    public void lockInterruptibly() throws InterruptedException {
        Thread me = Thread.currentThread();
        synchronized (this) {
            while (owner != null && owner != me) wait();
            owner = me;
            holds++;
        }
    }

    public boolean tryLock() {
        Thread me = Thread.currentThread();
        synchronized (this) {
            if (owner != null && owner != me) return false;
            owner = me;
            holds++;
            return true;
        }
    }

    public boolean tryLock(long time, TimeUnit unit) throws InterruptedException {
        Thread me = Thread.currentThread();
        long deadline = System.currentTimeMillis() + unit.toMillis(time);
        synchronized (this) {
            while (owner != null && owner != me) {
                long left = deadline - System.currentTimeMillis();
                if (left <= 0) return false;
                wait(left);
            }
            owner = me;
            holds++;
            return true;
        }
    }

    public void unlock() {
        synchronized (this) {
            if (owner != Thread.currentThread()) throw new IllegalMonitorStateException();
            if (--holds == 0) {
                owner = null;
                notifyAll();
            }
        }
    }

    public Condition newCondition() {
        return new Cond();
    }

    public boolean isLocked() {
        synchronized (this) {
            return owner != null;
        }
    }

    public boolean isHeldByCurrentThread() {
        synchronized (this) {
            return owner == Thread.currentThread();
        }
    }

    public int getHoldCount() {
        synchronized (this) {
            return owner == Thread.currentThread() ? holds : 0;
        }
    }

    // A condition: await releases the lock, waits for a signal, and takes the lock again.
    private final class Cond implements Condition {
        private int signals;
        private int waiters;

        public void await() throws InterruptedException {
            int saved;
            synchronized (ReentrantLock.this) {
                if (owner != Thread.currentThread()) throw new IllegalMonitorStateException();
                saved = holds;
                holds = 0;
                owner = null;
                ReentrantLock.this.notifyAll();
                waiters++;
            }
            synchronized (this) {
                while (signals == 0) wait();
                signals--;
            }
            synchronized (ReentrantLock.this) {
                while (owner != null) ReentrantLock.this.wait();
                owner = Thread.currentThread();
                holds = saved;
            }
        }

        public boolean await(long time, TimeUnit unit) throws InterruptedException {
            long deadline = System.currentTimeMillis() + unit.toMillis(time);
            int saved;
            synchronized (ReentrantLock.this) {
                if (owner != Thread.currentThread()) throw new IllegalMonitorStateException();
                saved = holds;
                holds = 0;
                owner = null;
                ReentrantLock.this.notifyAll();
                waiters++;
            }
            boolean signalled = false;
            synchronized (this) {
                while (signals == 0) {
                    long left = deadline - System.currentTimeMillis();
                    if (left <= 0) break;
                    wait(left);
                }
                if (signals > 0) {
                    signals--;
                    signalled = true;
                } else {
                    waiters--;  // timed out: no longer waiting for a signal
                }
            }
            synchronized (ReentrantLock.this) {
                while (owner != null) ReentrantLock.this.wait();
                owner = Thread.currentThread();
                holds = saved;
            }
            return signalled;
        }

        public void signal() {
            synchronized (this) {
                if (waiters > 0) {
                    waiters--;
                    signals++;
                    notifyAll();
                }
            }
        }

        public void signalAll() {
            synchronized (this) {
                signals += waiters;
                waiters = 0;
                notifyAll();
            }
        }
    }
}
