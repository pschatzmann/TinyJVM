public class ControlFlowTest {
    static int fib(int n) { return n < 2 ? n : fib(n - 1) + fib(n - 2); }

    static String dense(int k) {
        switch (k) {
            case 1: return "one";
            case 2: return "two";
            case 3: return "three";
            case 4: return "four";
            default: return "other";
        }
    }

    static String sparse(int k) {
        switch (k) {
            case -1000: return "neg";
            case 7: return "seven";
            case 100000: return "big";
            default: return "none";
        }
    }

    public static void main(String[] args) {
        System.out.println(fib(15));

        int sum = 0;
        for (int i = 0; i < 100; i++) {
            if (i % 3 == 0) continue;
            if (i > 50) break;
            sum += i;
        }
        System.out.println(sum);

        int n = 0;
        while (n < 1000) n += 37;
        System.out.println(n);

        int m = 10;
        do { m -= 3; } while (m > 0);
        System.out.println(m);

        outer:
        for (int i = 0; i < 5; i++) {
            for (int j = 0; j < 5; j++) {
                if (i * j == 6) {
                    System.out.println("found " + i + " " + j);
                    break outer;
                }
            }
        }

        System.out.println(dense(1) + dense(4) + dense(9));
        System.out.println(sparse(-1000) + sparse(7) + sparse(100000) + sparse(3));

        boolean t = true, f = false;
        if (t && !f || f && t) System.out.println("logic ok");
        if (!(t == f)) System.out.println("eq ok");

        long big = 0;
        for (long k = 0; k < 10; k++) big += k * k;
        System.out.println(big);

        int bits = 0;
        for (int k = 0; k < 1000; k++) bits ^= k;
        System.out.println(bits);

        int i2 = 5;
        i2 += 3;
        i2 *= 2;
        i2 -= 1;
        i2 >>= 1;
        System.out.println(i2);
        i2++;
        ++i2;
        System.out.println(i2--);
        System.out.println(i2);
    }
}
