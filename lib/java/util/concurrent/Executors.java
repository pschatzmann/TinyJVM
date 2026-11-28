package java.util.concurrent;

// Factories of executors (java.util.concurrent.Executors). The threads of the default factory are daemon
// threads, so an idle pool does not keep the VM running after main() returns.
/**
 * Factory methods for executor services and thread pools.
 */
public class Executors {
    private Executors() {
    }

    public static ThreadFactory defaultThreadFactory() {
        return new DefaultThreadFactory();
    }

    public static ExecutorService newSingleThreadExecutor() {
        return new ThreadPoolExecutor(1, defaultThreadFactory());
    }

    public static ExecutorService newSingleThreadExecutor(ThreadFactory threadFactory) {
        return new ThreadPoolExecutor(1, threadFactory);
    }

    public static ExecutorService newFixedThreadPool(int nThreads) {
        return new ThreadPoolExecutor(nThreads, defaultThreadFactory());
    }

    public static ExecutorService newFixedThreadPool(int nThreads, ThreadFactory threadFactory) {
        return new ThreadPoolExecutor(nThreads, threadFactory);
    }

    public static ExecutorService newCachedThreadPool() {
        return new ThreadPoolExecutor(Integer.MAX_VALUE, defaultThreadFactory());
    }

    private static int poolNumber;

    private static final class DefaultThreadFactory implements ThreadFactory {
        private final int pool;
        private int threadNumber;

        DefaultThreadFactory() {
            synchronized (Executors.class) {
                pool = ++poolNumber;
            }
        }

        public Thread newThread(Runnable r) {
            Thread t = new Thread(r, "pool-" + pool + "-thread-" + (++threadNumber));
            t.setDaemon(true);
            return t;
        }
    }
}
