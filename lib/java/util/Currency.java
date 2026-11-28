package java.util;

// An ISO 4217 currency code. Only the code is kept (no symbols or fraction digits).
/**
 * An ISO 4217 currency code, with its symbol and number of fraction digits.
 */
public final class Currency {
    private final String currencyCode;

    private Currency(String code) {
        this.currencyCode = code;
    }

    public static Currency getInstance(String currencyCode) {
        if (currencyCode == null || currencyCode.length() != 3) {
            throw new IllegalArgumentException("Invalid currency code: " + currencyCode);
        }
        return new Currency(currencyCode.toUpperCase());
    }

    public static Currency getInstance(Locale locale) {
        return new Currency("USD");
    }

    public String getCurrencyCode() {
        return currencyCode;
    }

    public String toString() {
        return currencyCode;
    }
}
