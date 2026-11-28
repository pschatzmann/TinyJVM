import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.Comparator;
import java.util.List;
import java.util.function.BiFunction;
import java.util.function.Consumer;
import java.util.function.Function;
import java.util.function.IntBinaryOperator;
import java.util.function.Predicate;
import java.util.function.Supplier;

public class LambdaTest {
    static int counter = 0;

    static int twice(int x) { return 2 * x; }

    String tag = "obj";

    String describe(String s) { return tag + ":" + s; }

    public static void main(String[] args) {
        // Non-capturing lambda, boxed through Function<Integer, Integer>.
        Function<Integer, Integer> square = x -> x * x;
        System.out.println(square.apply(7));

        // Capturing a local and a field of the enclosing instance.
        int base = 100;
        Function<Integer, Integer> addBase = x -> x + base;
        System.out.println(addBase.apply(5));

        // Static method reference, and a primitive-returning interface.
        Function<Integer, Integer> doubler = LambdaTest::twice;
        System.out.println(doubler.apply(21));
        IntBinaryOperator max = Math::max;
        System.out.println(max.applyAsInt(3, 9));

        // Bound instance method reference.
        LambdaTest t = new LambdaTest();
        Function<String, String> bound = t::describe;
        System.out.println(bound.apply("x"));

        // Unbound instance method reference: the first argument is the receiver.
        Function<String, Integer> len = String::length;
        System.out.println(len.apply("hello"));

        // Constructor reference.
        Supplier<List<String>> make = ArrayList::new;
        List<String> list = make.get();
        list.add("a");
        System.out.println(list);

        // Runnable with a side effect on a static field.
        Runnable inc = () -> counter++;
        inc.run();
        inc.run();
        System.out.println("counter " + counter);

        // Comparator lambda, with the default reversed() method.
        List<String> words = new ArrayList<String>(Arrays.asList("pear", "fig", "banana"));
        Collections.sort(words, (a, b) -> a.length() - b.length());
        System.out.println(words);
        Comparator<String> byLength = (a, b) -> a.length() - b.length();
        Collections.sort(words, byLength.reversed());
        System.out.println(words);

        // Predicate with and/negate defaults; Consumer with a captured list.
        Predicate<String> startsA = s -> s.startsWith("a");
        System.out.println(startsA.negate().test("apple") + " " + startsA.test("apple"));
        List<Integer> seen = new ArrayList<Integer>();
        Consumer<Integer> record = seen::add;
        record.accept(4);
        record.accept(8);
        System.out.println(seen);

        // Two captured values and a two-argument interface with boxing.
        int offset = 3;
        BiFunction<Integer, Integer, Integer> combine = (a, b) -> a * b + offset;
        System.out.println(combine.apply(4, 5));

        // Lambdas inside lambdas.
        Function<Integer, Function<Integer, Integer>> adder = a -> b -> a + b;
        System.out.println(adder.apply(10).apply(32));
    }
}
