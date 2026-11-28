package java.text;

import java.math.BigDecimal;
import java.math.RoundingMode;

// Formats numbers with a pattern such as "#,##0.00", "0.###", "#%" or "0.00E0" (the
// patterns of the JDK DecimalFormat, for the US English symbols). Rounds half-even by
// default, as the JDK does.
/**
 * Formats and parses numbers with a pattern, such as "#,##0.00".
 */
public class DecimalFormat extends NumberFormat {
    private String positivePrefix = "";
    private String positiveSuffix = "";
    private String negativePrefix = "-";
    private String negativeSuffix = "";
    private int groupingSize = 3;
    private int multiplier = 1;
    private boolean scientific;
    private int minimumExponentDigits = 1;
    private String pattern;
    private boolean hasIntegerPattern;

    public DecimalFormat() {
        this("#,##0.###");
    }

    public DecimalFormat(String pattern) {
        applyPattern(pattern);
    }

    public void applyPattern(String pattern) {
        this.pattern = pattern;
        String positive = pattern;
        int semi = indexOfUnquoted(pattern, ';');
        String negative = null;
        if (semi >= 0) {
            positive = pattern.substring(0, semi);
            negative = pattern.substring(semi + 1);
        }
        // The positive pattern: prefix, number part, suffix. Quoted text is literal.
        int start = 0;
        while (start < positive.length() && "#0,.".indexOf(positive.charAt(start)) < 0) start++;
        int end = start;
        while (end < positive.length() && "#0,.E".indexOf(positive.charAt(end)) >= 0) end++;
        String prefix = unquote(positive.substring(0, start));
        String number = positive.substring(start, end);
        String suffix = unquote(positive.substring(end));
        multiplier = prefix.indexOf('%') >= 0 || suffix.indexOf('%') >= 0 ? 100 : 1;
        positivePrefix = prefix;
        positiveSuffix = suffix;
        negativePrefix = "-" + prefix;
        negativeSuffix = suffix;
        if (negative != null) {
            int ns = 0;
            while (ns < negative.length() && "#0,.".indexOf(negative.charAt(ns)) < 0) ns++;
            int ne = ns;
            while (ne < negative.length() && "#0,.E".indexOf(negative.charAt(ne)) >= 0) ne++;
            negativePrefix = unquote(negative.substring(0, ns));
            negativeSuffix = unquote(negative.substring(ne));
        }

        int e = number.indexOf('E');
        scientific = e >= 0;
        String mantissa = scientific ? number.substring(0, e) : number;
        if (scientific) {
            String exp = number.substring(e + 1);
            minimumExponentDigits = exp.length();
        }
        int dot = mantissa.indexOf('.');
        String integer = dot >= 0 ? mantissa.substring(0, dot) : mantissa;
        String fraction = dot >= 0 ? mantissa.substring(dot + 1) : "";
        hasIntegerPattern = integer.length() > 0;
        int comma = integer.lastIndexOf(',');
        groupingUsed = comma >= 0;
        groupingSize = comma >= 0 ? integer.length() - comma - 1 : 3;
        minimumIntegerDigits = 0;
        for (int i = 0; i < integer.length(); i++) {
            if (integer.charAt(i) == '0') minimumIntegerDigits++;
        }
        minimumFractionDigits = 0;
        maximumFractionDigits = 0;
        for (int i = 0; i < fraction.length(); i++) {
            if (fraction.charAt(i) == '0') minimumFractionDigits++;
            maximumFractionDigits++;
        }
        maximumIntegerDigits = scientific ? minimumIntegerDigits : 40;
        if (minimumIntegerDigits == 0 && !scientific && maximumFractionDigits == 0) minimumIntegerDigits = 1;
    }

    public String toPattern() {
        return pattern;
    }

    private static int indexOfUnquoted(String s, char c) {
        boolean quoted = false;
        for (int i = 0; i < s.length(); i++) {
            char x = s.charAt(i);
            if (x == '\'') quoted = !quoted;
            else if (x == c && !quoted) return i;
        }
        return -1;
    }

    private static String unquote(String s) {
        StringBuilder sb = new StringBuilder();
        boolean quoted = false;
        for (int i = 0; i < s.length(); i++) {
            char c = s.charAt(i);
            if (c == '\'') {
                if (i + 1 < s.length() && s.charAt(i + 1) == '\'') {
                    sb.append('\'');
                    i++;
                } else {
                    quoted = !quoted;
                }
            } else {
                sb.append(c);
            }
        }
        return sb.toString();
    }

    public StringBuffer format(double number, StringBuffer result, FieldPosition pos) {
        if (Double.isNaN(number)) return result.append("NaN");
        boolean negative = number < 0 || (number == 0 && 1 / number < 0);
        if (Double.isInfinite(number)) {
            return result.append(negative ? negativePrefix : positivePrefix).append('∞')
                    .append(negative ? negativeSuffix : positiveSuffix);
        }
        return formatDecimal(toDecimal(Math.abs(number)), negative, result);
    }

    public StringBuffer format(long number, StringBuffer result, FieldPosition pos) {
        return formatDecimal(BigDecimal.valueOf(Math.abs(number)), number < 0, result);
    }

    private StringBuffer formatDecimal(BigDecimal value, boolean negative, StringBuffer result) {
        BigDecimal v = value.multiply(BigDecimal.valueOf(multiplier));
        String digits;
        if (scientific) {
            int exponent = 0;
            if (v.signum() != 0) {
                exponent = v.precision() - v.scale() - 1;
                exponent -= minimumIntegerDigits - 1;
            }
            BigDecimal mantissa = v.movePointLeft(exponent).setScale(maximumFractionDigits, roundingMode);
            if (mantissa.compareTo(BigDecimal.TEN.pow(minimumIntegerDigits)) >= 0) {
                exponent++;
                mantissa = v.movePointLeft(exponent).setScale(maximumFractionDigits, roundingMode);
            }
            digits = plainDigits(mantissa, 1);
            String exp = Integer.toString(Math.abs(exponent));
            StringBuilder sb = new StringBuilder(digits).append('E').append(exponent < 0 ? "-" : "");
            for (int k = exp.length(); k < minimumExponentDigits; k++) sb.append('0');
            digits = sb.append(exp).toString();
        } else {
            BigDecimal rounded = v.setScale(maximumFractionDigits, roundingMode);
            digits = plainDigits(rounded, minimumIntegerDigits);
        }
        result.append(negative ? negativePrefix : positivePrefix).append(digits)
                .append(negative ? negativeSuffix : positiveSuffix);
        return result;
    }

    // The digits of a decimal, with at least minInt integer digits, grouped if enabled, and
    // with trailing zeros of the fraction removed down to the minimum fraction digits.
    private String plainDigits(BigDecimal d, int minInt) {
        String plain = d.abs().toPlainString();
        int dot = plain.indexOf('.');
        String integer = dot >= 0 ? plain.substring(0, dot) : plain;
        String fraction = dot >= 0 ? plain.substring(dot + 1) : "";
        while (fraction.length() > minimumFractionDigits && fraction.endsWith("0")) {
            fraction = fraction.substring(0, fraction.length() - 1);
        }
        if (integer.equals("0")) integer = "";
        StringBuilder ib = new StringBuilder();
        for (int k = integer.length(); k < minInt; k++) ib.append('0');
        ib.append(integer);
        String whole = ib.toString();
        if (groupingUsed && groupingSize > 0 && whole.length() > groupingSize) {
            StringBuilder grouped = new StringBuilder();
            int first = whole.length() % groupingSize;
            if (first > 0) grouped.append(whole, 0, first);
            for (int i = first; i < whole.length(); i += groupingSize) {
                if (grouped.length() > 0) grouped.append(',');
                grouped.append(whole, i, i + groupingSize);
            }
            whole = grouped.toString();
        }
        // A zero integer part prints as "0" (unless the pattern has no integer section).
        if (whole.length() == 0 && hasIntegerPattern) whole = "0";
        StringBuilder out = new StringBuilder(whole);
        for (int k = fraction.length(); k < minimumFractionDigits; k++) fraction += "0";
        if (fraction.length() > 0) out.append('.').append(fraction);
        return out.toString();
    }

    public Number parse(String text, ParsePosition pos) {
        int start = pos.getIndex();
        boolean negative = false;
        String rest = text.substring(start);
        if (negativePrefix.length() > 0 && rest.startsWith(negativePrefix)) {
            negative = true;
            start += negativePrefix.length();
        } else if (positivePrefix.length() > 0 && rest.startsWith(positivePrefix)) {
            start += positivePrefix.length();
        }
        StringBuilder digits = new StringBuilder();
        int i = start;
        boolean seenDot = false;
        while (i < text.length()) {
            char c = text.charAt(i);
            if (c >= '0' && c <= '9') {
                digits.append(c);
            } else if (c == ',' && groupingUsed) {
                // grouping separator
            } else if (c == '.' && !seenDot && !parseIntegerOnly) {
                seenDot = true;
                digits.append('.');
            } else {
                break;
            }
            i++;
        }
        if (digits.length() == 0 || digits.toString().equals(".")) {
            pos.setErrorIndex(start);
            return null;
        }
        pos.setIndex(i);
        BigDecimal value = new BigDecimal(digits.toString());
        value = value.divide(BigDecimal.valueOf(multiplier));
        if (negative) value = value.negate();
        if (value.stripTrailingZeros().scale() <= 0 && value.abs().compareTo(BigDecimal.valueOf(Long.MAX_VALUE)) <= 0) {
            return value.longValue();
        }
        return value.doubleValue();
    }

    public boolean equals(Object obj) {
        return obj instanceof DecimalFormat && ((DecimalFormat) obj).pattern.equals(pattern);
    }

    public int hashCode() {
        return pattern.hashCode();
    }
}
