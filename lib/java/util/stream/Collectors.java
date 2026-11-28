package java.util.stream;

import java.util.ArrayList;
import java.util.Collections;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.function.BiConsumer;
import java.util.function.BinaryOperator;
import java.util.function.Function;
import java.util.function.Supplier;

// Common collectors (java.util.stream.Collectors).
/**
 * Collectors for the common reductions: lists, sets, maps, joins and counts.
 */
public final class Collectors {
    private Collectors() {}

    private static <T, A, R> Collector<T, A, R> collector(final Supplier<A> supplier,
            final BiConsumer<A, T> accumulator, final Function<A, R> finisher) {
        return new Collector<T, A, R>() {
            public Supplier<A> supplier() { return supplier; }
            public BiConsumer<A, T> accumulator() { return accumulator; }
            public BinaryOperator<A> combiner() {
                return new BinaryOperator<A>() {
                    public A apply(A a, A b) { throw new UnsupportedOperationException("combine"); }
                };
            }
            public Function<A, R> finisher() { return finisher; }
            public Set<Characteristics> characteristics() { return Collections.emptySet(); }
        };
    }

    public static <T, C extends java.util.Collection<T>> Collector<T, ?, C> toCollection(
            final Supplier<C> collectionFactory) {
        return collector(collectionFactory, new BiConsumer<C, T>() {
            public void accept(C c, T t) { c.add(t); }
        }, new Function<C, C>() {
            public C apply(C c) { return c; }
        });
    }

    public static <T, A, R, RR> Collector<T, A, RR> collectingAndThen(final Collector<T, A, R> downstream,
            final Function<R, RR> finisher) {
        return Collector.of(downstream.supplier(), downstream.accumulator(), downstream.combiner(),
                new Function<A, RR>() {
                    public RR apply(A a) { return finisher.apply(downstream.finisher().apply(a)); }
                });
    }

    public static <T> Collector<T, ?, List<T>> toList() {
        return collector(new Supplier<List<T>>() {
            public List<T> get() { return new ArrayList<T>(); }
        }, new BiConsumer<List<T>, T>() {
            public void accept(List<T> list, T t) { list.add(t); }
        }, new Function<List<T>, List<T>>() {
            public List<T> apply(List<T> list) { return list; }
        });
    }

    public static <T> Collector<T, ?, Set<T>> toSet() {
        return collector(new Supplier<Set<T>>() {
            public Set<T> get() { return new HashSet<T>(); }
        }, new BiConsumer<Set<T>, T>() {
            public void accept(Set<T> set, T t) { set.add(t); }
        }, new Function<Set<T>, Set<T>>() {
            public Set<T> apply(Set<T> set) { return set; }
        });
    }

    public static <T> Collector<T, ?, Long> counting() {
        return collector(new Supplier<long[]>() {
            public long[] get() { return new long[1]; }
        }, new BiConsumer<long[], T>() {
            public void accept(long[] count, T t) { count[0]++; }
        }, new Function<long[], Long>() {
            public Long apply(long[] count) { return count[0]; }
        });
    }

    public static <T, K, U> Collector<T, ?, java.util.Map<K, U>> toMap(
            final java.util.function.Function<? super T, ? extends K> keyMapper,
            final java.util.function.Function<? super T, ? extends U> valueMapper) {
        return toMap(keyMapper, valueMapper, null, new Supplier<java.util.Map<K, U>>() {
            public java.util.Map<K, U> get() { return new java.util.HashMap<K, U>(); }
        });
    }

    public static <T, K, U> Collector<T, ?, java.util.Map<K, U>> toMap(
            final java.util.function.Function<? super T, ? extends K> keyMapper,
            final java.util.function.Function<? super T, ? extends U> valueMapper,
            final java.util.function.BinaryOperator<U> mergeFunction) {
        return toMap(keyMapper, valueMapper, mergeFunction, new Supplier<java.util.Map<K, U>>() {
            public java.util.Map<K, U> get() { return new java.util.HashMap<K, U>(); }
        });
    }

    public static <T, K, U, M extends java.util.Map<K, U>> Collector<T, ?, M> toMap(
            final java.util.function.Function<? super T, ? extends K> keyMapper,
            final java.util.function.Function<? super T, ? extends U> valueMapper,
            final java.util.function.BinaryOperator<U> mergeFunction,
            final Supplier<M> mapFactory) {
        return collector(mapFactory, new BiConsumer<M, T>() {
            public void accept(M map, T element) {
                K key = keyMapper.apply(element);
                U value = valueMapper.apply(element);
                if (map.containsKey(key)) {
                    if (mergeFunction == null) {
                        throw new IllegalStateException("Duplicate key " + key + " (attempted merging values "
                                + map.get(key) + " and " + value + ")");
                    }
                    map.put(key, mergeFunction.apply(map.get(key), value));
                } else {
                    map.put(key, value);
                }
            }
        }, new Function<M, M>() {
            public M apply(M map) { return map; }
        });
    }

    public static Collector<CharSequence, ?, String> joining() {
        return joining("", "", "");
    }

    public static Collector<CharSequence, ?, String> joining(CharSequence delimiter) {
        return joining(delimiter, "", "");
    }

    public static Collector<CharSequence, ?, String> joining(final CharSequence delimiter,
            final CharSequence prefix, final CharSequence suffix) {
        return collector(new Supplier<List<String>>() {
            public List<String> get() { return new ArrayList<String>(); }
        }, new BiConsumer<List<String>, CharSequence>() {
            public void accept(List<String> parts, CharSequence s) { parts.add(String.valueOf(s)); }
        }, new Function<List<String>, String>() {
            public String apply(List<String> parts) {
                StringBuilder sb = new StringBuilder();
                sb.append(prefix);
                for (int i = 0; i < parts.size(); i++) {
                    if (i > 0) sb.append(delimiter);
                    sb.append(parts.get(i));
                }
                return sb.append(suffix).toString();
            }
        });
    }
}
