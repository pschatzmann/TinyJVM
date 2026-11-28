package java.util;

import java.io.IOException;
import java.io.InputStream;

// A resource bundle read from a .properties file (java.util.PropertyResourceBundle).
/**
 * A resource bundle read from a properties file.
 */
public class PropertyResourceBundle extends ResourceBundle {
    private final Properties properties;

    public PropertyResourceBundle(InputStream stream) throws IOException {
        properties = new Properties();
        properties.load(stream);
    }

    protected Object handleGetObject(String key) {
        if (key == null) throw new NullPointerException();
        return properties.getProperty(key);
    }

    public Enumeration<String> getKeys() {
        Set<String> keys = new HashSet<String>();
        for (Object key : properties.keySet()) {
            keys.add((String) key);
        }
        return Collections.enumeration(keys);
    }
}
