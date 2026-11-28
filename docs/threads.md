# Threads

Java threads are green threads inside the interpreter (`src/tinyjvm/detail/Threads.h`). They
run one at a time on the thread that drives the VM, need no RTOS, and work on every board.

- `Thread` (`start`, `join`, `sleep`, `yield`, `interrupt`, `isAlive`, `currentThread`), `synchronized`
  methods and blocks, and `Object.wait`/`notify`/`notifyAll` behave as in the JDK.
- Threads switch when they sleep, wait, join or block on a monitor, and every few thousand
  backward branches and calls (`TJVM_TIME_SLICE`). Each started thread has a value stack of
  `TJVM_THREAD_STACK_SLOTS` slots.
- A thread that blocks inside a native call, or inside class initialization, is waited for
  from a nested scheduler: the other threads still run, but this thread cannot be switched out
  until the call returns.
- Host programs: `main` returns after every thread has finished. On a device, call
  `vm.pumpThreads()` from `loop()` so the other threads run between calls into Java.
- Not provided yet: daemon threads (every thread is waited for), `ThreadGroup`, uncaught-exception
  handlers and `Thread.State`; `java.util.concurrent` executors, locks and latches are not provided.
