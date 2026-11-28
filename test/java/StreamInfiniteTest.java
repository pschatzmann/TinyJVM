import java.util.Arrays;
import java.util.stream.Collectors;
import java.util.stream.Stream;

// Infinite streams: Stream.iterate and Stream.generate are read lazily, and the
// short-circuiting operations end them. The output is the JDK's.
public class StreamInfiniteTest {
    public static void main(String[] args) {
        System.out.println(Stream.iterate(1, x -> x * 2).limit(8).collect(Collectors.toList()));
        System.out.println(Stream.iterate(1, x -> x + 1).filter(x -> x % 7 == 0).findFirst().get());
        System.out.println(Stream.iterate(1, x -> x <= 20, x -> x + 3).map(x -> x * x).collect(Collectors.toList()));
        System.out.println(Stream.generate(() -> "ab").limit(3).collect(Collectors.joining("-")));

        int[] counter = {0};
        System.out.println(Stream.generate(() -> counter[0]++).skip(5).limit(3).collect(Collectors.toList()));
        System.out.println("counter " + counter[0]);

        System.out.println(Stream.iterate(1, x -> x + 1).anyMatch(x -> x > 100));
        System.out.println(Stream.iterate(1, x -> x + 1).map(x -> x * 3).limit(4).reduce(0, Integer::sum));
        System.out.println(Stream.iterate(10, x -> x - 1).limit(5).sorted().collect(Collectors.toList()));
        System.out.println(Stream.concat(Stream.iterate(0, x -> x + 1).limit(3), Stream.of(9, 8))
                .collect(Collectors.toList()));
        System.out.println(Stream.of(4, 4, 5, 4, 6).distinct().collect(Collectors.toList()));
        System.out.println(Stream.iterate("a", s -> s + "b").skip(2).findFirst().get());
        System.out.println(Stream.iterate(1, x -> x + 1).limit(0).count());
        System.out.println(Arrays.toString(Stream.iterate(3, x -> x + 3).limit(4).toArray()));

        // Each element is computed when the next stage asks for it.
        Stream.iterate(1, x -> x + 1)
                .peek(x -> System.out.println("peek " + x))
                .filter(x -> x % 2 == 0)
                .limit(2)
                .forEach(x -> System.out.println("got " + x));
    }
}
