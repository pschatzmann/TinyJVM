package java.lang;

import java.util.Comparator;

// The order of String.CASE_INSENSITIVE_ORDER (the VM fills that field from instance(), see Builtins.h).
final class CaseInsensitiveOrder implements Comparator<String> {
    private static final CaseInsensitiveOrder INSTANCE = new CaseInsensitiveOrder();

    private CaseInsensitiveOrder() {
    }

    static Comparator<String> instance() {
        return INSTANCE;
    }

    public int compare(String a, String b) {
        return a.compareToIgnoreCase(b);
    }
}
