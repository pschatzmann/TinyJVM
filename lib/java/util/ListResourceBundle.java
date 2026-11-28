package java.util;

/**
 * A resource bundle whose resources are defined in code, as a list of key-value pairs.
 */
public abstract class ListResourceBundle extends ResourceBundle {
    private Map<String, Object> lookup;

    public ListResourceBundle() {}

    protected abstract Object[][] getContents();

    private synchronized Map<String, Object> lookup() {
        if (lookup == null) {
            Map<String, Object> table = new HashMap<String, Object>();
            Object[][] contents = getContents();
            for (int i = 0; i < contents.length; i++) {
                table.put((String) contents[i][0], contents[i][1]);
            }
            lookup = table;
        }
        return lookup;
    }

    protected final Object handleGetObject(String key) {
        if (key == null) throw new NullPointerException();
        return lookup().get(key);
    }

    public Enumeration<String> getKeys() {
        final Iterator<String> it = lookup().keySet().iterator();
        return new Enumeration<String>() {
            public boolean hasMoreElements() { return it.hasNext(); }
            public String nextElement() { return it.next(); }
        };
    }
}
