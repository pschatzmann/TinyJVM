package java.util.concurrent;

import java.util.ArrayList;
import java.util.LinkedList;
import java.util.List;

// An executor with up to a fixed number of worker threads (java.util.concurrent.ThreadPoolExecutor, without
// the queue and rejection policies of the JDK). A worker starts when a task is submitted and no worker is idle;
// it ends when the executor is shut down and its queue is empty.
/**
 * An executor that runs tasks on a pool of threads.
 */
public class ThreadPoolExecutor implements ExecutorService {
    private final int maxThreads;
    private final ThreadFactory factory;
    private final LinkedList<Runnable> queue = new LinkedList<Runnable>();
    private final List<Thread> threads = new ArrayList<Thread>();
    private int idle;
    private boolean shutdown;

    public ThreadPoolExecutor(int maxThreads, ThreadFactory factory) {
        if (maxThreads < 1) {
            throw new IllegalArgumentException();
        }
        if (factory == null) {
            throw new NullPointerException();
        }
        this.maxThreads = maxThreads;
        this.factory = factory;
    }

    public void execute(Runnable command) {
        if (command == null) {
            throw new NullPointerException();
        }
        synchronized (this) {
            if (shutdown) {
                throw new RejectedExecutionException("executor has been shut down");
            }
            queue.add(command);
            if (idle < queue.size() && threads.size() < maxThreads) {
                Thread t = factory.newThread(new Worker());
                threads.add(t);
                t.start();
            }
            notifyAll();
        }
    }

    public synchronized void shutdown() {
        shutdown = true;
        notifyAll();
    }

    public synchronized List<Runnable> shutdownNow() {
        shutdown = true;
        List<Runnable> rest = new ArrayList<Runnable>(queue);
        queue.clear();
        notifyAll();
        return rest;
    }

    public synchronized boolean isShutdown() {
        return shutdown;
    }

    public synchronized boolean isTerminated() {
        return shutdown && threads.isEmpty();
    }

    public synchronized boolean awaitTermination(long timeout, TimeUnit unit) throws InterruptedException {
        long deadline = System.currentTimeMillis() + unit.toMillis(timeout);
        while (!isTerminated()) {
            long left = deadline - System.currentTimeMillis();
            if (left <= 0) {
                return false;
            }
            wait(left);
        }
        return true;
    }

    public <T> Future<T> submit(Callable<T> task) {
        FutureTask<T> future = new FutureTask<T>(task);
        execute(future);
        return future;
    }

    public Future<?> submit(final Runnable task) {
        return submit(new Callable<Object>() {
            public Object call() {
                task.run();
                return null;
            }
        });
    }

    private final class Worker implements Runnable {
        public void run() {
            while (true) {
                Runnable task;
                synchronized (ThreadPoolExecutor.this) {
                    while (queue.isEmpty() && !shutdown) {
                        idle++;
                        try {
                            ThreadPoolExecutor.this.wait();
                        } catch (InterruptedException e) {
                            // Woken up: the loop checks the queue again.
                        } finally {
                            idle--;
                        }
                    }
                    if (queue.isEmpty()) {
                        threads.remove(Thread.currentThread());
                        ThreadPoolExecutor.this.notifyAll();
                        return;
                    }
                    task = queue.removeFirst();
                }
                try {
                    task.run();
                } catch (Throwable t) {
                    t.printStackTrace();
                }
            }
        }
    }
}
