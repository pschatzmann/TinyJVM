package java.util;

// A task that a Timer runs once or repeatedly (java.util.TimerTask).
/**
 * A task that a Timer runs once or repeatedly.
 */
public abstract class TimerTask implements Runnable {
    final Object lock = new Object();
    int state;          // 0 = virgin, 1 = scheduled, 2 = executed (or cancelled)
    long nextExecutionTime;
    long period;        // 0: one-shot; > 0: fixed delay; < 0: fixed rate (negated)

    protected TimerTask() {
    }

    public abstract void run();

    public boolean cancel() {
        synchronized (lock) {
            boolean result = state == 1;
            state = 2;
            return result;
        }
    }

    public long scheduledExecutionTime() {
        synchronized (lock) {
            return period < 0 ? nextExecutionTime + period : nextExecutionTime - period;
        }
    }
}
