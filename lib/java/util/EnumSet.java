package java.util;

// A set of enum constants, stored as a bit per ordinal.
/**
 * A set of the constants of one enum type, stored as bit flags.
 */
public class EnumSet<E extends Enum<E>> extends AbstractSet<E> {
    final Class<E> elementType;
    final E[] universe;
    final boolean[] present;
    private int size;

    EnumSet(Class<E> elementType) {
        this.elementType = elementType;
        this.universe = constantsOf(elementType);
        this.present = new boolean[universe.length];
    }

    // The constants of an enum class, through its static values() method.
    @SuppressWarnings("unchecked")
    static <E> E[] constantsOf(Class<E> type) {
        try {
            return (E[]) type.getMethod("values").invoke(null);
        } catch (Exception e) {
            throw new IllegalArgumentException(type.getName() + " is not an enum class", e);
        }
    }

    public static <E extends Enum<E>> EnumSet<E> noneOf(Class<E> elementType) {
        return new EnumSet<E>(elementType);
    }

    public static <E extends Enum<E>> EnumSet<E> allOf(Class<E> elementType) {
        EnumSet<E> set = new EnumSet<E>(elementType);
        for (E e : set.universe) set.add(e);
        return set;
    }

    public static <E extends Enum<E>> EnumSet<E> of(E e) {
        return of(e, (E[]) new Enum[0]);
    }

    public static <E extends Enum<E>> EnumSet<E> of(E e1, E e2) {
        return of(e1, (E[]) new Enum[] {e2});
    }

    public static <E extends Enum<E>> EnumSet<E> of(E e1, E e2, E e3) {
        return of(e1, (E[]) new Enum[] {e2, e3});
    }

    public static <E extends Enum<E>> EnumSet<E> of(E e1, E e2, E e3, E e4) {
        return of(e1, (E[]) new Enum[] {e2, e3, e4});
    }

    public static <E extends Enum<E>> EnumSet<E> of(E e1, E e2, E e3, E e4, E e5) {
        return of(e1, (E[]) new Enum[] {e2, e3, e4, e5});
    }

    public static <E extends Enum<E>> EnumSet<E> of(E first, E... rest) {
        EnumSet<E> set = new EnumSet<E>(first.getDeclaringClass());
        set.add(first);
        for (E e : rest) set.add(e);
        return set;
    }

    public static <E extends Enum<E>> EnumSet<E> copyOf(Collection<E> c) {
        if (c instanceof EnumSet) {
            EnumSet<E> src = (EnumSet<E>) c;
            EnumSet<E> set = new EnumSet<E>(src.elementType);
            set.addAll(src);
            return set;
        }
        if (c.isEmpty()) throw new IllegalArgumentException("collection is empty");
        EnumSet<E> set = new EnumSet<E>(c.iterator().next().getDeclaringClass());
        set.addAll(c);
        return set;
    }

    public boolean add(E e) {
        if (e == null) throw new NullPointerException();
        int i = e.ordinal();
        if (present[i]) return false;
        present[i] = true;
        size++;
        return true;
    }

    public boolean remove(Object o) {
        if (!(o instanceof Enum)) return false;
        int i = ((Enum<?>) o).ordinal();
        if (i >= present.length || universe[i] != o || !present[i]) return false;
        present[i] = false;
        size--;
        return true;
    }

    public boolean contains(Object o) {
        if (!(o instanceof Enum)) return false;
        int i = ((Enum<?>) o).ordinal();
        return i < present.length && universe[i] == o && present[i];
    }

    public int size() {
        return size;
    }

    public void clear() {
        for (int i = 0; i < present.length; i++) present[i] = false;
        size = 0;
    }

    public Iterator<E> iterator() {
        return new Iterator<E>() {
            private int next = advance(0);
            private int last = -1;

            private int advance(int from) {
                int i = from;
                while (i < present.length && !present[i]) i++;
                return i;
            }

            public boolean hasNext() {
                return next < present.length;
            }

            public E next() {
                if (next >= present.length) throw new NoSuchElementException();
                last = next;
                next = advance(next + 1);
                return universe[last];
            }

            public void remove() {
                if (last < 0) throw new IllegalStateException();
                EnumSet.this.remove(universe[last]);
                last = -1;
            }
        };
    }
}
