import java.math.BigDecimal;
import java.math.BigInteger;
import java.math.MathContext;
import java.math.RoundingMode;

public class MathApiTest {
    public static void main(String[] args) {
        BigInteger a = new BigInteger("123456789012345678901234567890");
        BigInteger b = BigInteger.valueOf(987654321L);
        System.out.println(a.add(b));
        System.out.println(a.subtract(b));
        System.out.println(a.multiply(b));
        System.out.println(a.divide(b));
        System.out.println(a.mod(b) + " " + a.remainder(b));
        System.out.println(b.pow(3));
        System.out.println(a.compareTo(b) + " " + b.signum() + " " + a.negate().signum());
        System.out.println(BigInteger.valueOf(48).gcd(BigInteger.valueOf(180)));
        System.out.println(BigInteger.valueOf(4).modPow(BigInteger.valueOf(13), BigInteger.valueOf(497)));
        System.out.println(BigInteger.ONE.shiftLeft(100));
        System.out.println(a.bitLength() + " " + b.bitCount() + " " + a.toString(16));
        System.out.println(BigInteger.valueOf(97).isProbablePrime(20) + " " + BigInteger.valueOf(91).isProbablePrime(20));
        System.out.println(new BigInteger("-42").abs().intValue() + " " + a.longValue());

        BigDecimal x = new BigDecimal("1.25");
        BigDecimal y = new BigDecimal("3.5");
        System.out.println(x.add(y) + " " + x.subtract(y) + " " + x.multiply(y));
        System.out.println(x.setScale(1, RoundingMode.HALF_UP) + " " + x.setScale(1, RoundingMode.HALF_EVEN));
        System.out.println(new BigDecimal("10").divide(new BigDecimal("4")));
        System.out.println(new BigDecimal("1").divide(new BigDecimal("3"), new MathContext(10)));
        System.out.println(x.scale() + " " + x.precision() + " " + x.compareTo(y) + " " + x.signum());
        System.out.println(new BigDecimal("123.4500").stripTrailingZeros());
        System.out.println(RoundingMode.valueOf("CEILING") + " " + RoundingMode.HALF_UP.ordinal());
        System.out.println(new BigDecimal("2.5").setScale(0, RoundingMode.HALF_EVEN) + " "
                + new BigDecimal("-2.5").setScale(0, RoundingMode.HALF_UP));
        System.out.println(BigDecimal.valueOf(42L, 3));
        // exact comparisons, and rounded values (Double.toString prints fewer digits than the JDK)
        System.out.println((Math.toRadians(180) == Math.PI) + " " + (Math.toDegrees(Math.PI) == 180.0) + " "
                + Math.round(Math.toRadians(45.5) * 1e9) + " " + Math.round(Math.toDegrees(1) * 1e9));
    }
}
