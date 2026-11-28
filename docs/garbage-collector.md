# Garbage collector

- Mark-and-sweep, non-moving, triggered when the heap reaches its threshold, or when an allocation would exceed the limit.
- Instance fields and reference arrays are scanned precisely using per-class reference maps.
- The interpreter stack is scanned conservatively: a stale value can keep an object alive, never free a live one.
- Collections only happen inside allocation. Native code that allocates several objects must keep the
  earlier ones reachable (the built-in code does this with `VM::tempRoots_`).
