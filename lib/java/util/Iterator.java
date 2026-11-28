package java.util;

import java.util.function.Consumer;

// The Java 5 abstract methods, plus the Java 8 default methods.
public interface Iterator<E> {
    boolean hasNext();

    E next();

    default void remove() {
        throw new UnsupportedOperationException("remove");
    }

    default void forEachRemaining(Consumer<? super E> action) {
        while (hasNext()) action.accept(next());
    }
}
