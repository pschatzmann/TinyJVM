package java.util.concurrent;

// Runs a task (java.util.concurrent.Executor). The VM has green threads, see java.lang.Thread.
/**
 * An object that runs submitted tasks.
 */
public interface Executor {
    void execute(Runnable command);
}
