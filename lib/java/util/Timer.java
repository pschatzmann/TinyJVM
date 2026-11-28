package java.util;

// Runs tasks on one background thread (java.util.Timer). Tasks run in the order of their times.
/**
 * Runs TimerTask objects once or repeatedly on a background thread.
 */
public class Timer {
    private final ArrayList<TimerTask> queue = new ArrayList<TimerTask>();
    private final Thread thread;
    private boolean cancelled;

    public Timer() {
        this("Timer-" + serial(), false);
    }

    public Timer(boolean isDaemon) {
        this("Timer-" + serial(), isDaemon);
    }

    public Timer(String name) {
        this(name, false);
    }

    public Timer(String name, boolean isDaemon) {
        thread = new Thread(new Runnable() {
            public void run() {
                loop();
            }
        }, name);
        thread.setDaemon(isDaemon);
        thread.start();
    }

    private static int serialNumber = 0;

    private static synchronized int serial() {
        return serialNumber++;
    }

    public void schedule(TimerTask task, long delay) {
        if (delay < 0) throw new IllegalArgumentException("Negative delay.");
        sched(task, System.currentTimeMillis() + delay, 0);
    }

    public void schedule(TimerTask task, long delay, long period) {
        if (delay < 0) throw new IllegalArgumentException("Negative delay.");
        if (period <= 0) throw new IllegalArgumentException("Non-positive period.");
        sched(task, System.currentTimeMillis() + delay, period);
    }

    public void scheduleAtFixedRate(TimerTask task, long delay, long period) {
        if (delay < 0) throw new IllegalArgumentException("Negative delay.");
        if (period <= 0) throw new IllegalArgumentException("Non-positive period.");
        sched(task, System.currentTimeMillis() + delay, -period);
    }

    private void sched(TimerTask task, long time, long period) {
        synchronized (queue) {
            if (cancelled) throw new IllegalStateException("Timer already cancelled.");
            synchronized (task.lock) {
                if (task.state != 0) throw new IllegalStateException("Task already scheduled or cancelled");
                task.state = 1;
                task.nextExecutionTime = time;
                task.period = period;
            }
            insert(task);
            queue.notifyAll();
        }
    }

    // Keeps the queue ordered by execution time.
    private void insert(TimerTask task) {
        int i = queue.size();
        while (i > 0 && queue.get(i - 1).nextExecutionTime > task.nextExecutionTime) i--;
        queue.add(i, task);
    }

    private void loop() {
        for (;;) {
            TimerTask task;
            synchronized (queue) {
                while (!cancelled && queue.isEmpty()) {
                    try {
                        queue.wait();
                    } catch (InterruptedException e) {
                        return;
                    }
                }
                if (cancelled) return;
                task = queue.get(0);
                long wait = task.nextExecutionTime - System.currentTimeMillis();
                if (wait > 0) {
                    try {
                        queue.wait(wait);
                    } catch (InterruptedException e) {
                        return;
                    }
                    continue;
                }
                queue.remove(0);
                synchronized (task.lock) {
                    if (task.state != 1) continue;
                    if (task.period == 0) {
                        task.state = 2;
                    } else if (task.period > 0) {
                        task.nextExecutionTime = System.currentTimeMillis() + task.period;
                        insert(task);
                    } else {
                        task.nextExecutionTime = task.nextExecutionTime - task.period;
                        insert(task);
                    }
                }
            }
            task.run();
        }
    }

    public void cancel() {
        synchronized (queue) {
            cancelled = true;
            queue.clear();
            queue.notifyAll();
        }
    }

    public int purge() {
        int removed = 0;
        synchronized (queue) {
            for (int i = queue.size() - 1; i >= 0; i--) {
                TimerTask t = queue.get(i);
                synchronized (t.lock) {
                    if (t.state == 2) {
                        queue.remove(i);
                        removed++;
                    }
                }
            }
        }
        return removed;
    }
}
