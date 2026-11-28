import java.lang.reflect.Method;

// Threads that block inside nested calls (a method invoked by reflection): the other
// threads run while the blocked call waits, and the blocked thread continues afterwards.
public class NestedThreadTest {
    static final Object lock = new Object();
    static int shared;

    public static void napThenAdd(int ms, int amount) throws InterruptedException {
        Thread.sleep(ms);
        synchronized (lock) {
            shared += amount;
        }
    }

    public static void main(String[] args) throws Exception {
        final Method nap = NestedThreadTest.class.getMethod("napThenAdd", int.class, int.class);
        final StringBuilder log = new StringBuilder();
        Thread reflective = new Thread(new Runnable() {
            public void run() {
                try {
                    nap.invoke(null, 30, 5);
                    log.append("reflective-done ");
                } catch (Exception e) {
                    log.append("failed ").append(e).append(' ');
                }
            }
        });
        Thread plain = new Thread(new Runnable() {
            public void run() {
                try {
                    NestedThreadTest.napThenAdd(5, 7);
                    log.append("plain-done ");
                } catch (InterruptedException e) {
                    log.append("interrupted ");
                }
            }
        });
        reflective.start();
        plain.start();
        reflective.join();
        plain.join();
        // The completion order depends on the timing of the sleeps, so the two results are printed sorted.
        String[] done = log.toString().trim().split(" ");
        java.util.Arrays.sort(done);
        StringBuilder sorted = new StringBuilder();
        for (int i = 0; i < done.length; i++) sorted.append(i > 0 ? " " : "").append(done[i]);
        System.out.println(sorted.toString());
        System.out.println("shared " + shared);

        // A monitor held across a sleep in a nested call blocks the other thread.
        synchronized (lock) {
            Thread waiter = new Thread(new Runnable() {
                public void run() {
                    synchronized (lock) {
                        shared += 100;
                    }
                }
            });
            waiter.start();
            Thread.sleep(10);
            System.out.println("waiter alive while locked " + waiter.isAlive());
            shared += 1;
        }
        Thread.currentThread().getName();
        Thread.sleep(5);
        System.out.println("shared " + shared);
    }
}
