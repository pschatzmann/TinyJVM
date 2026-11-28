import java.util.ArrayList;
import java.util.List;

// Green threads: start and join, synchronized methods, wait and notify, sleep order,
// interrupts and timed joins. The output does not depend on the scheduling.
public class ThreadTest {
    static class Counter {
        private int value;

        synchronized void increment() {
            value++;
        }

        synchronized int get() {
            return value;
        }
    }

    static class Buffer {
        private final List<Integer> items = new ArrayList<Integer>();

        synchronized void put(int x) throws InterruptedException {
            while (items.size() >= 1) wait();
            items.add(x);
            notifyAll();
        }

        synchronized int take() throws InterruptedException {
            while (items.isEmpty()) wait();
            int x = items.remove(0);
            notifyAll();
            return x;
        }
    }

    public static void main(String[] args) throws Exception {
        System.out.println(Thread.currentThread().getName());

        // start and join; the body runs in the thread
        final int[] result = new int[1];
        Thread worker = new Thread(new Runnable() {
            public void run() {
                result[0] = 6 * 7;
            }
        }, "worker");
        System.out.println(worker.getName() + " alive before start: " + worker.isAlive());
        worker.start();
        worker.join();
        System.out.println("result " + result[0] + " alive after join: " + worker.isAlive());

        // synchronized counter shared by four threads
        final Counter counter = new Counter();
        List<Thread> threads = new ArrayList<Thread>();
        for (int t = 0; t < 4; t++) {
            Thread th = new Thread(new Runnable() {
                public void run() {
                    for (int i = 0; i < 1000; i++) counter.increment();
                }
            });
            threads.add(th);
            th.start();
        }
        for (Thread th : threads) th.join();
        System.out.println("counter " + counter.get());

        // wait and notify: a one-slot buffer between a producer and a consumer
        final Buffer buffer = new Buffer();
        final StringBuilder seen = new StringBuilder();
        Thread producer = new Thread(new Runnable() {
            public void run() {
                try {
                    for (int i = 0; i < 5; i++) buffer.put(i);
                } catch (InterruptedException e) {
                    System.out.println("producer interrupted");
                }
            }
        });
        Thread consumer = new Thread(new Runnable() {
            public void run() {
                try {
                    for (int i = 0; i < 5; i++) seen.append(buffer.take());
                } catch (InterruptedException e) {
                    System.out.println("consumer interrupted");
                }
            }
        });
        producer.start();
        consumer.start();
        producer.join();
        consumer.join();
        System.out.println("consumed " + seen);

        // sleep: the shorter sleep finishes first
        final List<String> order = new ArrayList<String>();
        Thread slow = new Thread(new Runnable() {
            public void run() {
                try {
                    Thread.sleep(120);
                } catch (InterruptedException e) {
                }
                synchronized (order) {
                    order.add("slow");
                }
            }
        });
        Thread fast = new Thread(new Runnable() {
            public void run() {
                try {
                    Thread.sleep(20);
                } catch (InterruptedException e) {
                }
                synchronized (order) {
                    order.add("fast");
                }
            }
        });
        slow.start();
        fast.start();
        slow.join();
        fast.join();
        System.out.println("order " + order);

        // interrupt a sleeping thread
        Thread sleeper = new Thread(new Runnable() {
            public void run() {
                try {
                    Thread.sleep(60000);
                    System.out.println("woke up");
                } catch (InterruptedException e) {
                    System.out.println("sleep interrupted");
                }
            }
        });
        sleeper.start();
        Thread.sleep(10);
        sleeper.interrupt();
        sleeper.join();
        System.out.println("sleeper done " + sleeper.isAlive());

        // a timed join returns while the thread still runs
        Thread long1 = new Thread(new Runnable() {
            public void run() {
                try {
                    Thread.sleep(3000);
                } catch (InterruptedException e) {
                    System.out.println("long interrupted");
                }
            }
        });
        long1.start();
        long1.join(20);
        System.out.println("timed join alive " + long1.isAlive());
        long1.interrupt();
        long1.join();
        System.out.println("end");
    }
}
