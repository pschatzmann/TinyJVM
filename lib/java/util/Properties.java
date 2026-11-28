package java.util;

import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.io.BufferedReader;

// A persistent map of string keys and values, loaded from the key=value format
// of java.util.Properties.load(InputStream) (ISO-8859-1, with unicode escapes).
/**
 * A set of string key-value pairs, which can be read from and written to a stream.
 */
public class Properties extends Hashtable<Object, Object> {
    protected Properties defaults;

    public Properties() {
        this(null);
    }

    public Properties(Properties defaults) {
        this.defaults = defaults;
    }

    public synchronized Object setProperty(String key, String value) {
        return put(key, value);
    }

    public String getProperty(String key) {
        Object value = get(key);
        if (value instanceof String) return (String) value;
        return defaults != null ? defaults.getProperty(key) : null;
    }

    public String getProperty(String key, String defaultValue) {
        String value = getProperty(key);
        return value != null ? value : defaultValue;
    }

    // The keys of this table (the defaults are not included).
    public Enumeration<?> propertyNames() {
        return Collections.enumeration(new HashSet<Object>(keySet()));
    }

    public Set<String> stringPropertyNames() {
        Set<String> names = new HashSet<String>();
        for (Object key : keySet()) {
            if (key instanceof String) names.add((String) key);
        }
        return names;
    }

    // Writes the properties as "key=value" lines (no escaping beyond line breaks, and no date comment).
    public void store(java.io.OutputStream out, String comments) throws IOException {
        java.io.Writer w = new java.io.OutputStreamWriter(out, "ISO-8859-1");
        for (Object key : keySet()) {
            w.write(String.valueOf(key) + "=" + String.valueOf(get(key)) + "\n");
        }
        w.flush();
    }

    public synchronized void load(InputStream inStream) throws IOException {
        BufferedReader reader = new BufferedReader(new InputStreamReader(inStream, "ISO-8859-1"));
        String line;
        while ((line = reader.readLine()) != null) {
            String trimmed = line.trim();
            if (trimmed.length() == 0 || trimmed.charAt(0) == '#' || trimmed.charAt(0) == '!') continue;
            int sep = 0;
            while (sep < trimmed.length()) {
                char c = trimmed.charAt(sep);
                if (c == '\\') {
                    sep += 2;
                    continue;
                }
                if (c == '=' || c == ':' || c == ' ' || c == '\t') break;
                sep++;
            }
            String key = unescape(trimmed.substring(0, Math.min(sep, trimmed.length())));
            String value = "";
            if (sep < trimmed.length()) {
                int start = sep;
                while (start < trimmed.length() && " \t".indexOf(trimmed.charAt(start)) >= 0) start++;
                if (start < trimmed.length() && (trimmed.charAt(start) == '=' || trimmed.charAt(start) == ':')) {
                    start++;
                }
                while (start < trimmed.length() && " \t".indexOf(trimmed.charAt(start)) >= 0) start++;
                value = unescape(trimmed.substring(start));
            }
            put(key, value);
        }
    }

    // Resolves backslash escapes (tab, newline, CR, form feed, unicode escapes, others).
    private static String unescape(String s) {
        StringBuilder out = new StringBuilder(s.length());
        for (int i = 0; i < s.length(); i++) {
            char c = s.charAt(i);
            if (c != '\\' || i + 1 >= s.length()) {
                out.append(c);
                continue;
            }
            char n = s.charAt(++i);
            if (n == 't') out.append('\t');
            else if (n == 'n') out.append('\n');
            else if (n == 'r') out.append('\r');
            else if (n == 'f') out.append('\f');
            else if (n == 'u' && i + 4 < s.length()) {
                out.append((char) Integer.parseInt(s.substring(i + 1, i + 5), 16));
                i += 4;
            } else out.append(n);
        }
        return out.toString();
    }
}
