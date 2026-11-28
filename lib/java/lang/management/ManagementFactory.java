package java.lang.management;

// Access to the management beans (java.lang.management.ManagementFactory). The VM reports the heap
// from its own limits; the non-heap memory and the finalization queue are empty.
/**
 * Gives access to the management beans of the VM. Only memory information is provided.
 */
public class ManagementFactory {
    private static final MemoryMXBean MEMORY = new MemoryBean();

    private ManagementFactory() {
    }

    public static MemoryMXBean getMemoryMXBean() {
        return MEMORY;
    }

    private static class MemoryBean implements MemoryMXBean {
        public MemoryUsage getHeapMemoryUsage() {
            Runtime rt = Runtime.getRuntime();
            long max = rt.maxMemory();
            long total = rt.totalMemory();
            long used = total - rt.freeMemory();
            return new MemoryUsage(total, used, total, max);
        }

        public MemoryUsage getNonHeapMemoryUsage() {
            return new MemoryUsage(0L, 0L, 0L, -1L);
        }

        public int getObjectPendingFinalizationCount() {
            return 0;
        }

        public void gc() {
            System.gc();
        }
    }
}
