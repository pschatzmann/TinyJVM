class AppException extends Exception {
    private final int code;

    AppException(String message, int code) {
        super(message);
        this.code = code;
    }

    int getCode() { return code; }
}

public class ExceptionsTest {
    static int depth = 0;

    static void thrower(int n) throws AppException {
        if (n > 2) throw new AppException("too deep: " + n, n);
        thrower(n + 1);
    }

    static int withFinally(boolean fail) {
        try {
            if (fail) throw new IllegalStateException("bad state");
            return 1;
        } catch (IllegalStateException e) {
            System.out.println("handler: " + e.getMessage());
            return 2;
        } finally {
            System.out.println("finally runs");
        }
    }

    static void rethrow() {
        try {
            Object o = null;
            o.hashCode();
        } catch (NullPointerException e) {
            System.out.println("rethrowing");
            throw new RuntimeException("wrapped");
        }
    }

    public static void main(String[] args) {
        try {
            thrower(0);
            System.out.println("not reached");
        } catch (AppException e) {
            System.out.println(e.getMessage() + " code=" + e.getCode());
        }

        System.out.println(withFinally(false));
        System.out.println(withFinally(true));

        try {
            rethrow();
        } catch (RuntimeException e) {
            System.out.println("outer got " + e.getMessage());
        }

        try {
            try {
                throw new UnsupportedOperationException("inner");
            } finally {
                System.out.println("inner finally");
            }
        } catch (UnsupportedOperationException e) {
            System.out.println("caught " + e.getMessage());
        }

        try {
            String s = "abc";
            System.out.println(s.charAt(10));
        } catch (IndexOutOfBoundsException e) {
            System.out.println("index error");
        }

        try {
            throw new Error("custom error");
        } catch (Throwable t) {
            System.out.println("throwable: " + t.getMessage());
        }

        int caught = 0;
        for (int i = 0; i < 5; i++) {
            try {
                if (i % 2 == 0) throw new IllegalArgumentException();
            } catch (IllegalArgumentException e) {
                caught++;
            }
        }
        System.out.println("caught " + caught);
        System.out.println("end");
    }
}
