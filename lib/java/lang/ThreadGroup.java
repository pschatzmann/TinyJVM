package java.lang;

// A group of threads (java.lang.ThreadGroup). The VM runs all threads in one group, named "main".
/**
 * A set of threads. The VM has one group, main, which every thread belongs to.
 */
public class ThreadGroup {
    static final ThreadGroup MAIN = new ThreadGroup("main");

    private final String name;

    public ThreadGroup(String name) {
        this.name = name;
    }

    public int activeCount() {
        return Thread.activeCount();
    }

    // The threads of the group are not listed: the count is 0.
    public int enumerate(Thread[] list) {
        return 0;
    }

    public boolean isDaemon() {
        return false;
    }

    public void setDaemon(boolean daemon) {
    }

    public final String getName() {
        return name;
    }

    public String toString() {
        return getClass().getName() + "[name=" + name + "]";
    }
}
