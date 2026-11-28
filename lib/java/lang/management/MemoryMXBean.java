package java.lang.management;

// The memory management bean (java.lang.management.MemoryMXBean).
public interface MemoryMXBean {
    MemoryUsage getHeapMemoryUsage();

    MemoryUsage getNonHeapMemoryUsage();

    int getObjectPendingFinalizationCount();

    void gc();
}
