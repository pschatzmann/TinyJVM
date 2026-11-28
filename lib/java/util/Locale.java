package java.util;

// Minimal Locale: identity and the common constants. TinyJVM has no locale
// data; formatting uses the same (root) conventions for every locale.
/**
 * A language, country and variant that identifies a region for formatting and text.
 */
public final class Locale {
    public static final Locale ENGLISH = new Locale("en", "");
    public static final Locale US = new Locale("en", "US");
    public static final Locale ROOT = new Locale("", "");
    public static final Locale UK = new Locale("en", "GB");
    public static final Locale FRANCE = new Locale("fr", "FR");
    public static final Locale GERMANY = new Locale("de", "DE");

    private final String language;
    private final String country;

    public Locale(String language, String country) {
        this.language = language.toLowerCase();
        this.country = country.toUpperCase();
    }

    public Locale(String language, String country, String variant) {
        this(language, country);
    }

    public Locale(String language) {
        this(language, "");
    }

    public static Locale getDefault() { return US; }

    // The default locale of a category; all categories use the same default.
    public static Locale getDefault(Category category) { return US; }

    // The categories of locale-sensitive data (java.util.Locale.Category).
    public enum Category {
        DISPLAY, FORMAT
    }

    public static Locale[] getAvailableLocales() { return new Locale[] {US}; }

    public String getLanguage() { return language; }

    public String getCountry() { return country; }

    public String toString() {
        return country.length() == 0 ? language : language + "_" + country;
    }

    public boolean equals(Object o) {
        return o instanceof Locale && ((Locale) o).language.equals(language) && ((Locale) o).country.equals(country);
    }

    public int hashCode() {
        return language.hashCode() * 31 + country.hashCode();
    }

    // A locale from a language tag such as "en-US" (the language and the region).
    public static Locale forLanguageTag(String languageTag) {
        String[] parts = languageTag.split("-");
        if (parts.length == 1) return new Locale(parts[0]);
        return new Locale(parts[0], parts[1]);
    }
}
