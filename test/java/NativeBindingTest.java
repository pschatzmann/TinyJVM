public class NativeBindingTest {
    // Implemented in C++ by the test runner (bindNative).
    static native int twice(int v);

    public static void main(String[] args) {
        System.out.println(twice(21));
        System.out.println(twice(twice(-4)));
        try {
            System.out.println(missing(1));
        } catch (UnsatisfiedLinkError e) {
            System.out.println("unbound native");
        }
    }

    static native int missing(int v);
}
