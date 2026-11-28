# Native methods

Declare `static native` in Java and bind it in C++:

```cpp
vm.bindNative("com/example/Gpio", "write", "(II)V", gpioWrite);
```

Native functions receive the argument slots (`long`/`double` take two) and write the
result to `ret`. Return `false` after `vm.throwNew("java/lang/IllegalStateException", msg)`
to raise a Java exception.

A native is a plain function pointer, so it cannot capture state. Keep the state it needs in a
static (the desktop GUI keeps its device in a static pointer set by `bindCanvas()`; see
`src/tinyjvm/gui/CanvasNatives.h`). Bind every native before the first call into Java.

You can also define whole classes in C++ with `ClassBuilder`:

```cpp
ClassBuilder(vm, "com/example/Led", "java/lang/Object")
    .method("on", "()V", ledOn, true)
    .done();
```
