package java.util;

import java.io.IOException;
import java.io.InputStream;

// Resource bundles. A bundle is a .properties file on the class path (for example javax/servlet/LocalStrings.properties),
// or a class supplied by the application. The locale variants are searched from the most specific to the base name.
/**
 * Localized resources, such as messages, looked up by key for a locale.
 */
public abstract class ResourceBundle {
    protected ResourceBundle parent;

    // The base name and the candidate suffixes of a locale, most specific first.
    private static List<String> candidates(String baseName, Locale locale) {
        List<String> names = new ArrayList<String>();
        String language = locale.getLanguage();
        String country = locale.getCountry();
        if (language.length() > 0 && country.length() > 0) names.add(baseName + "_" + language + "_" + country);
        if (language.length() > 0) names.add(baseName + "_" + language);
        names.add(baseName);
        return names;
    }

    public static final ResourceBundle getBundle(String baseName, Locale locale) {
        ResourceBundle result = null;
        List<String> names = candidates(baseName, locale);
        // The least specific bundle is the parent of the more specific ones.
        for (int i = names.size() - 1; i >= 0; i--) {
            String path = names.get(i).replace('.', '/') + ".properties";
            InputStream in = ClassLoader.getSystemClassLoader().getResourceAsStream(path);
            if (in == null) continue;
            try {
                PropertyResourceBundle bundle = new PropertyResourceBundle(in);
                bundle.parent = result;
                result = bundle;
            } catch (IOException e) {
                throw new MissingResourceException("Can't read bundle " + path, baseName, "");
            } finally {
                try {
                    in.close();
                } catch (IOException ignored) {
                }
            }
        }
        if (result == null) {
            throw new MissingResourceException("Can't find bundle for base name " + baseName + ", locale " + locale,
                    baseName + "_" + locale, "");
        }
        return result;
    }

    public static final ResourceBundle getBundle(String baseName, Locale locale, ClassLoader loader) {
        return getBundle(baseName, locale);
    }

    public static final ResourceBundle getBundle(String baseName) {
        return getBundle(baseName, Locale.getDefault());
    }

    public ResourceBundle() {}

    public final Object getObject(String key) {
        Object obj = handleGetObject(key);
        if (obj == null) {
            if (parent != null) return parent.getObject(key);
            throw new MissingResourceException("Can't find resource for bundle " + getClass().getName()
                    + ", key " + key, getClass().getName(), key);
        }
        return obj;
    }

    public final String getString(String key) {
        return (String) getObject(key);
    }

    public final String[] getStringArray(String key) {
        return (String[]) getObject(key);
    }

    public boolean containsKey(String key) {
        return handleGetObject(key) != null;
    }

    protected abstract Object handleGetObject(String key);

    public abstract Enumeration<String> getKeys();
}
