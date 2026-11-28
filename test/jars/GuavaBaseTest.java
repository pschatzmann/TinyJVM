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

public class GuavaBaseTest {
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
        Optional<String> some = Optional.of("v");
        Optional<String> none = Optional.absent();
        System.out.println(some.isPresent() + " " + some.get() + " " + none.or("fallback") + " " + none.isPresent());
        System.out.println(Optional.fromNullable(null).orNull() + " " + some.transform(s -> s + "!").get());

        System.out.println(new Point(1, 2) + " " + new Point(1, 2).equals(new Point(1, 2)) + " " + new Point(3, 4).hashCode());
        System.out.println(Objects.equal("a", "a") + " " + Objects.equal(null, "a") + " " + Objects.hashCode(1, "x"));

        try {
            Preconditions.checkArgument(false, "bad value %s", 42);
        } catch (IllegalArgumentException e) {
            System.out.println("IAE " + e.getMessage());
        }
        try {
            Preconditions.checkNotNull(null, "missing %s", "thing");
        } catch (NullPointerException e) {
            System.out.println("NPE " + e.getMessage());
        }
        try {
            Preconditions.checkElementIndex(5, 3);
        } catch (IndexOutOfBoundsException e) {
            System.out.println("IOOBE " + e.getMessage());
        }
        Preconditions.checkState(true);
        System.out.println("state ok");
        try {
            Verify.verify(1 > 2, "math is %s", "broken");
        } catch (VerifyException e) {
            System.out.println("VE " + e.getMessage());
        }

    }
}
