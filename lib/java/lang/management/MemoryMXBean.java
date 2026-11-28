package java.lang.management;

// The memory management bean (java.lang.management.MemoryMXBean).
/**
 * Management bean for the memory usage of the VM.
 */
public interface MemoryMXBean {
    MemoryUsage getHeapMemoryUsage();

    MemoryUsage getNonHeapMemoryUsage();

    int getObjectPendingFinalizationCount();

    void gc();
}
