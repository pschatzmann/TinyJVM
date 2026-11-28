package java.lang;

// A thread of execution: a green thread of the VM (see src/tinyjvm/detail/Threads.h).
// The threads share the VM's objects and run one at a time; they switch at calls and
// loops, and when they sleep, wait, join or block on a monitor.
/**
 * A thread of execution. Threads are green threads that the interpreter switches between.
 */
public class Thread implements Runnable {
    public static final int MIN_PRIORITY = 1;
    public static final int NORM_PRIORITY = 5;
    public static final int MAX_PRIORITY = 10;

    private static int threadNumber = 0;
    private static long idCounter = 1;

    private final Runnable target;
    private volatile String name;
    private final long id;
    private boolean daemon;
    private int priority = NORM_PRIORITY;
    private boolean started;

    public Thread() {
        this((Runnable) null, (String) null);
    }

    public Thread(Runnable target) {
        this(target, null);
    }

    public Thread(String name) {
        this((Runnable) null, name);
    }

    public Thread(Runnable target, String name) {
        this.target = target;
        this.id = nextId();
        this.name = name != null ? name : "Thread-" + nextNumber();
    }

    // The group is not used: all threads are in one group (see ThreadGroup).
    public Thread(ThreadGroup group, Runnable target, String name) {
        this(target, name);
    }

    public Thread(ThreadGroup group, Runnable target) {
        this(target);
    }

    public Thread(ThreadGroup group, String name) {
        this(name);
    }

    private static synchronized long nextId() {
        return idCounter++;
    }

    private static synchronized int nextNumber() {
        return threadNumber++;
    }

    public void run() {
        if (target != null) target.run();
    }

    public synchronized void start() {
        if (started) throw new IllegalThreadStateException();
        started = true;
        start0();
    }

    private native void start0();

    // Waits for the thread to finish (or for millis milliseconds, when positive).
    public final void join() throws InterruptedException {
        join(0L);
    }

    public final void join(long millis) throws InterruptedException {
        join0(millis);
    }

    private native void join0(long millis) throws InterruptedException;

    // The states a thread can be in (java.lang.Thread.State).
    public enum State {
        NEW, RUNNABLE, BLOCKED, WAITING, TIMED_WAITING, TERMINATED
    }

    public State getState() {
        if (isAlive()) {
            return State.RUNNABLE;
        }
        return getName() == null ? State.NEW : State.TERMINATED;
    }

    public final boolean isAlive() {
        return isAlive0();
    }

    private native boolean isAlive0();

    public void interrupt() {
        interrupt0();
    }

    private native void interrupt0();

    public boolean isInterrupted() {
        return isInterrupted0(false);
    }

    public static boolean interrupted() {
        return currentThread().isInterrupted0(true);
    }

    private native boolean isInterrupted0(boolean clear);

    // All threads are in the group of main.
    public final ThreadGroup getThreadGroup() {
        return ThreadGroup.MAIN;
    }

    // The frames of the running thread (only the current thread has frames that can be read).
    private static native Object[] frames0();

    public StackTraceElement[] getStackTrace() {
        if (this != currentThread()) {
            return new StackTraceElement[0];
        }
        return StackTraceElement.fromTrace(frames0());
    }

    // The context class loader is the system loader (the VM's class sources).
    public ClassLoader getContextClassLoader() {
        return ClassLoader.getSystemClassLoader();
    }

    public void setContextClassLoader(ClassLoader cl) {
    }

    // The handler of uncaught exceptions (java.lang.Thread.UncaughtExceptionHandler). The VM reports
    // uncaught exceptions itself; the handlers are kept for the code that sets and reads them.
    public interface UncaughtExceptionHandler {
        void uncaughtException(Thread t, Throwable e);
    }

    private UncaughtExceptionHandler uncaughtHandler;
    private static UncaughtExceptionHandler defaultUncaughtHandler;

    public void setUncaughtExceptionHandler(UncaughtExceptionHandler handler) {
        uncaughtHandler = handler;
    }

    public UncaughtExceptionHandler getUncaughtExceptionHandler() {
        return uncaughtHandler;
    }

    public static void setDefaultUncaughtExceptionHandler(UncaughtExceptionHandler handler) {
        defaultUncaughtHandler = handler;
    }

    public static UncaughtExceptionHandler getDefaultUncaughtExceptionHandler() {
        return defaultUncaughtHandler;
    }

    public static Thread currentThread() {
        Thread t = current0();
        if (t == null) {
            // The main thread gets its object on first use.
            t = new Thread((Runnable) null, "main");
            bindMain0(t);
        }
        return t;
    }

    private static native Thread current0();

    private static native void bindMain0(Thread t);

    public static native void sleep(long millis) throws InterruptedException;

    public static void sleep(long millis, int nanos) throws InterruptedException {
        sleep(millis);
    }

    public static native void yield();

    // The VM does not count its threads: only the current one is reported.
    public static int activeCount() {
        return 1;
    }

    public final String getName() {
        return name;
    }

    public final void setName(String name) {
        if (name == null) throw new NullPointerException("name cannot be null");
        this.name = name;
    }

    public long getId() {
        return id;
    }

    public final long threadId() {
        return id;
    }

    public final boolean isDaemon() {
        return daemon;
    }

    public final void setDaemon(boolean on) {
        if (started) throw new IllegalThreadStateException();
        daemon = on;
    }

    public final int getPriority() {
        return priority;
    }

    public final void setPriority(int newPriority) {
        if (newPriority < MIN_PRIORITY || newPriority > MAX_PRIORITY) {
            throw new IllegalArgumentException();
        }
        priority = newPriority;
    }

    public String toString() {
        return "Thread[" + name + "," + priority + ",main]";
    }
}
