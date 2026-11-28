public class ArithmeticTest {
    static int idiv(int a, int b) { return a / b; }

    public static void main(String[] args) {
        int a = 17, b = 5;
        System.out.println(a + b);
        System.out.println(a - b);
        System.out.println(a * b);
        System.out.println(a / b);
        System.out.println(a % b);
        System.out.println(-a / b);
        System.out.println(-a % b);
        System.out.println(Integer.MAX_VALUE + 1);
        System.out.println(Integer.MIN_VALUE / -1);
        System.out.println(-Integer.MIN_VALUE);
        System.out.println((1 << 31) >> 31);
        System.out.println((-16) >>> 28);
        System.out.println(1 << 33);
        System.out.println(0xF0 & 0x3C);
        System.out.println(0xF0 | 0x0F);
        System.out.println(0xFF ^ 0x0F);
        System.out.println(~5);

        long x = 1L << 40;
        System.out.println(x);
        System.out.println(x + 3L);
        System.out.println(x * 1000L / 7L);
        System.out.println(-x % 1000L);
        System.out.println((x >> 20) + " " + (-x >>> 60));
        System.out.println(Long.MAX_VALUE);

        System.out.println(3.0f / 2.0f == 1.5f);
        System.out.println((int) 3.99);
        System.out.println((int) -3.99);
        System.out.println((int) 1e20);
        System.out.println((long) 1e30);
        System.out.println((int) Double.NaN);
        System.out.println((byte) 200);
        System.out.println((short) 70000);
        System.out.println((char) 65);
        System.out.println((long) 7 * (int) 3);
        System.out.println(5.5 % 2.0);
        System.out.println(10 / 4.0 > 2.4 ? 1 : 0);

        long cmp1 = 5L, cmp2 = 9L;
        System.out.println(cmp1 < cmp2 ? "lt" : "ge");
        double d = 0.1 + 0.2;
        System.out.println(d > 0.3 ? "gt" : "le");
        float f = Float.NaN;
        System.out.println(f < 1.0f ? "lt" : (f > 1.0f ? "gt" : "unordered"));

        try {
            idiv(1, 0);
        } catch (ArithmeticException e) {
            System.out.println("caught: " + e.getMessage());
        }
        try {
            long z = 0L;
            System.out.println(5L / z);
        } catch (ArithmeticException e) {
            System.out.println("long: " + e.getMessage());
        }
    }
}
