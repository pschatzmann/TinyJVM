package java.util;

/**
 * Thrown when a required resource, such as a key in a resource bundle, cannot be found.
 */
public class MissingResourceException extends RuntimeException {
    private final String className;
    private final String key;

    public MissingResourceException(String s, String className, String key) {
        super(s);
        this.className = className;
        this.key = key;
    }

    public String getClassName() { return className; }

    public String getKey() { return key; }
}
