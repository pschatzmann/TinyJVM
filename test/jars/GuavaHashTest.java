import com.google.common.base.MoreObjects;
import com.google.common.base.Objects;
import com.google.common.base.Optional;
import com.google.common.base.Preconditions;
import com.google.common.base.Stopwatch;
import com.google.common.base.Verify;
import com.google.common.base.VerifyException;
import com.google.common.base.Equivalence;
import com.google.common.hash.Hashing;
import com.google.common.math.IntMath;
import com.google.common.primitives.Longs;
import java.nio.charset.StandardCharsets;

public class GuavaHashTest {
    static final class Point {
        final int x;
        final int y;

        Point(int x, int y) {
            this.x = x;
            this.y = y;
        }

        @Override
        public boolean equals(Object o) {
            return o instanceof Point && ((Point) o).x == x && ((Point) o).y == y;
        }

        @Override
        public int hashCode() {
            return Objects.hashCode(x, y);
        }

        @Override
        public String toString() {
            return MoreObjects.toStringHelper(this).add("x", x).add("y", y).toString();
        }
    }

    public static void main(String[] args) {
        System.out.println(IntMath.gcd(84, 36) + " " + IntMath.pow(3, 4) + " " + IntMath.isPrime(97) + " " + IntMath.factorial(6));
        System.out.println(Longs.max(3L, 11L) + " " + Longs.compare(2L, 5L));

        System.out.println(Hashing.crc32().hashString("hello", StandardCharsets.UTF_8));
        System.out.println(Hashing.murmur3_32_fixed().hashInt(42).toString());

        Equivalence<String> ci = new Equivalence<String>() {
            protected boolean doEquivalent(String a, String b) {
                return a.equalsIgnoreCase(b);
            }

            protected int doHash(String s) {
                return s.toLowerCase().hashCode();
            }
        };
        System.out.println(ci.equivalent("AbC", "abc") + " " + ci.equivalent("a", "b"));
    }
}
