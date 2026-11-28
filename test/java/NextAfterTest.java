// Math.nextUp, nextDown and nextAfter. The results are printed as bit patterns, so the output
// does not depend on how the floating-point values are formatted.
public class NextAfterTest {
    static String d(double x) {
        return Long.toHexString(Double.doubleToLongBits(x));
    }

    static String f(float x) {
        return Integer.toHexString(Float.floatToIntBits(x));
    }

    public static void main(String[] args) {
        System.out.println(d(Math.nextUp(1.0)) + " " + d(Math.nextDown(1.0)));
        System.out.println(d(Math.nextUp(-1.0)) + " " + d(Math.nextDown(-1.0)));
        System.out.println(d(Math.nextUp(0.0)) + " " + d(Math.nextDown(0.0)));
        System.out.println(d(Math.nextUp(-0.0)) + " " + d(Math.nextDown(-0.0)));
        System.out.println(d(Math.nextUp(Double.MAX_VALUE)) + " " + d(Math.nextDown(Double.MAX_VALUE)));
        System.out.println(d(Math.nextUp(Double.POSITIVE_INFINITY)) + " " + d(Math.nextDown(Double.NEGATIVE_INFINITY)));
        System.out.println(Double.isNaN(Math.nextUp(Double.NaN)) + " " + Double.isNaN(Math.nextDown(Double.NaN)));
        System.out.println(d(Math.nextAfter(1.0, 2.0)) + " " + d(Math.nextAfter(1.0, 0.0)));
        System.out.println(d(Math.nextAfter(1.0, 1.0)) + " " + d(Math.nextAfter(0.0, -1.0)));
        System.out.println(f(Math.nextUp(1.0f)) + " " + f(Math.nextDown(1.0f)));
        System.out.println(f(Math.nextUp(0.0f)) + " " + f(Math.nextDown(-0.0f)));
        System.out.println(f(Math.nextAfter(2.0f, 3.0)) + " " + f(Math.nextAfter(2.0f, 1.0)));
        System.out.println(Math.nextUp(1.0) > 1.0);
    }
}
