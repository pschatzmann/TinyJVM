package java.util.concurrent.locks;

// A pair of locks: one shared by readers, one exclusive to writers (java.util.concurrent.locks.ReadWriteLock).
/**
 * A pair of locks, one for reading and one for writing.
 */
public interface ReadWriteLock {
    Lock readLock();

    Lock writeLock();
}
