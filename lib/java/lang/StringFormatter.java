package java.lang;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.Calendar;
import java.util.Date;
import java.util.IllegalFormatConversionException;
import java.util.IllegalFormatException;
import java.util.MissingFormatArgumentException;
import java.util.UnknownFormatConversionException;

// Implements String.format for the common conversions: s S d x X o f c b h n %,
// with argument index, flags (- 0 + , space), width and precision. The VM calls
// format() from the native String.format. Not supported: e, g, a, t and dates.
final class StringFormatter {
    private StringFormatter() {}

    static String format(String format, Object[] args) {
        StringBuilder out = new StringBuilder();
        int next = 0;
        int i = 0;
        int n = format.length();
        while (i < n) {
            char c = format.charAt(i);
            if (c != '%') {
                out.append(c);
                i++;
                continue;
            }
            i++;
            if (i >= n) throw new UnknownFormatConversionException("%");
            // Argument index: digits followed by '$'.
            int index = -1;
            int start = i;
            while (i < n && Character.isDigit(format.charAt(i))) i++;
            if (i < n && i > start && format.charAt(i) == '$') {
                index = Integer.parseInt(format.substring(start, i)) - 1;
                i++;
            } else {
                i = start;
            }
            // Flags.
            boolean left = false, zero = false, plus = false, comma = false, space = false;
            while (i < n && "-0+, ".indexOf(format.charAt(i)) >= 0) {
                switch (format.charAt(i)) {
                    case '-': left = true; break;
                    case '0': zero = true; break;
                    case '+': plus = true; break;
                    case ',': comma = true; break;
                    default: space = true; break;
                }
                i++;
            }
            int width = -1;
            start = i;
            while (i < n && Character.isDigit(format.charAt(i))) i++;
            if (i > start) width = Integer.parseInt(format.substring(start, i));
            int precision = -1;
            if (i < n && format.charAt(i) == '.') {
                i++;
                start = i;
                while (i < n && Character.isDigit(format.charAt(i))) i++;
                if (i == start) throw new IllegalFormatException("precision");
                precision = Integer.parseInt(format.substring(start, i));
            }
            if (i >= n) throw new UnknownFormatConversionException("%");
            char conv = format.charAt(i++);
            if (conv == 'n') {
                out.append('\n');
                continue;
            }
            if (conv == '%') {
                pad(out, "%", width, left, false);
                continue;
            }
            // Date and time: %t or %T followed by the conversion letter.
            char timeConv = 0;
            if (conv == 't' || conv == 'T') {
                if (i >= n) throw new UnknownFormatConversionException("t");
                timeConv = format.charAt(i++);
            }
            Object arg;
            if (index >= 0) {
                arg = args[index];
            } else {
                if (args == null || next >= args.length) {
                    throw new MissingFormatArgumentException("Format specifier '%" + conv + "'");
                }
                arg = args[next++];
            }
            String text = timeConv != 0 ? time(conv == 'T', timeConv, arg)
                    : convert(conv, arg, precision, comma, plus, space);
            if (zero && width > text.length() && !left && (conv == 'd' || conv == 'f' || conv == 'x' || conv == 'X' || conv == 'o')) {
                boolean negative = text.startsWith("-") || text.startsWith("+");
                String sign = negative ? text.substring(0, 1) : "";
                String digits = negative ? text.substring(1) : text;
                StringBuilder z = new StringBuilder(sign);
                for (int k = sign.length() + digits.length(); k < width; k++) z.append('0');
                out.append(z).append(digits);
            } else {
                pad(out, text, width, left, false);
            }
        }
        return out.toString();
    }

    private static void pad(StringBuilder out, String text, int width, boolean left, boolean zero) {
        int fill = width - text.length();
        if (!left) for (int k = 0; k < fill; k++) out.append(' ');
        out.append(text);
        if (left) for (int k = 0; k < fill; k++) out.append(' ');
    }

    private static String convert(char conv, Object arg, int precision, boolean comma, boolean plus, boolean space) {
        switch (conv) {
            case 's':
            case 'S': {
                String s = String.valueOf(arg);
                if (precision >= 0 && precision < s.length()) s = s.substring(0, precision);
                return conv == 'S' ? s.toUpperCase() : s;
            }
            case 'b':
            case 'B':
                return arg == null ? "false" : (arg instanceof Boolean ? arg.toString() : "true");
            case 'h':
            case 'H':
                return arg == null ? "null" : Integer.toHexString(arg.hashCode());
            case 'c':
            case 'C': {
                if (arg == null) return "null";
                char ch = arg instanceof Character ? (Character) arg : (char) ((Number) arg).intValue();
                return conv == 'C' ? String.valueOf(ch).toUpperCase() : String.valueOf(ch);
            }
            case 'd': {
                if (arg == null) return "null";
                long v;
                if (arg instanceof Long) v = (Long) arg;
                else if (arg instanceof Integer) v = (Integer) arg;
                else if (arg instanceof Short) v = (Short) arg;
                else if (arg instanceof Byte) v = (Byte) arg;
                else throw new IllegalFormatConversionException(conv, arg.getClass());
                String digits = v < 0 ? Long.toString(v).substring(1) : Long.toString(v);
                if (comma) digits = group(digits);
                return sign(v < 0, digits, plus, space);
            }
            case 'x':
            case 'X':
            case 'o': {
                if (arg == null) return "null";
                String s;
                if (arg instanceof Long) s = conv == 'o' ? Long.toOctalString((Long) arg) : Long.toHexString((Long) arg);
                else if (arg instanceof Integer) s = conv == 'o' ? Integer.toOctalString((Integer) arg) : Integer.toHexString((Integer) arg);
                else throw new IllegalFormatConversionException(conv, arg.getClass());
                return conv == 'X' ? s.toUpperCase() : s;
            }
            case 'e':
            case 'E': {
                if (arg == null) return "null";
                if (!(arg instanceof Double) && !(arg instanceof Float)) {
                    throw new IllegalFormatConversionException(conv, arg.getClass());
                }
                double v = arg instanceof Double ? (Double) arg : (Float) arg;
                if (Double.isNaN(v)) return "NaN";
                if (Double.isInfinite(v)) return v > 0 ? (plus ? "+Infinity" : "Infinity") : "-Infinity";
                String text = scientific(Math.abs(v), precision < 0 ? 6 : precision);
                if (conv == 'E') text = text.toUpperCase();
                return sign(v < 0 || (v == 0 && 1 / v < 0), text, plus, space);
            }
            case 'f': {
                if (arg == null) return "null";
                double v;
                if (arg instanceof Double) v = (Double) arg;
                else if (arg instanceof Float) v = (Float) arg;
                else throw new IllegalFormatConversionException(conv, arg.getClass());
                if (Double.isNaN(v)) return "NaN";
                if (Double.isInfinite(v)) return v > 0 ? (plus ? "+Infinity" : "Infinity") : "-Infinity";
                int scale = precision < 0 ? 6 : precision;
                BigDecimal bd = new BigDecimal(Double.toString(v)).setScale(scale, RoundingMode.HALF_UP);
                String plain = bd.abs().toPlainString();
                if (comma) {
                    int dot = plain.indexOf('.');
                    String whole = dot < 0 ? plain : plain.substring(0, dot);
                    String frac = dot < 0 ? "" : plain.substring(dot);
                    plain = group(whole) + frac;
                }
                return sign(bd.signum() < 0, plain, plus, space);
            }
            default:
                throw new UnknownFormatConversionException(String.valueOf(conv));
        }
    }

    // d.ddd e+XX, the form of C's %e (the exponent has at least two digits).
    private static String scientific(double v, int precision) {
        if (v == 0) {
            StringBuilder zero = new StringBuilder("0");
            if (precision > 0) {
                zero.append('.');
                for (int k = 0; k < precision; k++) zero.append('0');
            }
            return zero.append("e+00").toString();
        }
        BigDecimal exact = new BigDecimal(Double.toString(v));
        int exponent = exact.precision() - exact.scale() - 1;
        BigDecimal mantissa = exact.movePointLeft(exponent).setScale(precision, RoundingMode.HALF_UP);
        if (mantissa.compareTo(BigDecimal.TEN) >= 0) {   // 9.9999 rounded up to 10
            exponent++;
            mantissa = exact.movePointLeft(exponent).setScale(precision, RoundingMode.HALF_UP);
        }
        int abs = Math.abs(exponent);
        return mantissa.toPlainString() + "e" + (exponent < 0 ? "-" : "+") + (abs < 10 ? "0" : "") + abs;
    }

    // Date and time conversions (%tY, %tm, %tB, %tH, ...). The argument is a long (milliseconds
    // since the epoch), a Date, a Calendar or a java.time value. Times are in UTC unless the
    // value has a zone.
    private static String time(boolean upper, char c, Object arg) {
        if (arg == null) return "null";
        java.time.ZonedDateTime t;
        if (arg instanceof Long) {
            t = java.time.ZonedDateTime.ofInstant(java.time.Instant.ofEpochMilli((Long) arg), java.time.ZoneOffset.UTC);
        } else if (arg instanceof Date) {
            t = java.time.ZonedDateTime.ofInstant(java.time.Instant.ofEpochMilli(((Date) arg).getTime()), java.time.ZoneOffset.UTC);
        } else if (arg instanceof Calendar) {
            t = java.time.ZonedDateTime.ofInstant(java.time.Instant.ofEpochMilli(((Calendar) arg).getTimeInMillis()), java.time.ZoneOffset.UTC);
        } else if (arg instanceof java.time.ZonedDateTime) {
            t = (java.time.ZonedDateTime) arg;
        } else if (arg instanceof java.time.LocalDateTime) {
            t = ((java.time.LocalDateTime) arg).atZone(java.time.ZoneOffset.UTC);
        } else if (arg instanceof java.time.LocalDate) {
            t = ((java.time.LocalDate) arg).atStartOfDay(java.time.ZoneOffset.UTC);
        } else {
            throw new IllegalFormatConversionException(c, arg.getClass());
        }
        String text = timeField(c, t);
        return upper ? text.toUpperCase() : text;
    }

    private static final String[] MONTHS = {"January", "February", "March", "April", "May", "June", "July",
            "August", "September", "October", "November", "December"};
    private static final String[] DAYS = {"Monday", "Tuesday", "Wednesday", "Thursday", "Friday", "Saturday",
            "Sunday"};

    private static String timeField(char c, java.time.ZonedDateTime t) {
        int hour12 = t.getHour() % 12 == 0 ? 12 : t.getHour() % 12;
        switch (c) {
            case 'H': return pad2(t.getHour());
            case 'I': return pad2(hour12);
            case 'k': return Integer.toString(t.getHour());
            case 'l': return Integer.toString(hour12);
            case 'M': return pad2(t.getMinute());
            case 'S': return pad2(t.getSecond());
            case 'L': return pad(t.getNano() / 1000000, 3);
            case 'N': return pad(t.getNano(), 9);
            case 'p': return t.getHour() < 12 ? "am" : "pm";
            case 'z': return "+0000";
            case 'Z': return "UTC";
            case 's': return Long.toString(t.toEpochSecond());
            case 'Q': return Long.toString(t.toInstant().toEpochMilli());
            case 'B': return MONTHS[t.getMonthValue() - 1];
            case 'b':
            case 'h': return MONTHS[t.getMonthValue() - 1].substring(0, 3);
            case 'A': return DAYS[t.getDayOfWeek().getValue() - 1];
            case 'a': return DAYS[t.getDayOfWeek().getValue() - 1].substring(0, 3);
            case 'C': return pad2(t.getYear() / 100);
            case 'Y': return pad(t.getYear(), 4);
            case 'y': return pad2(t.getYear() % 100);
            case 'j': return pad(t.getDayOfYear(), 3);
            case 'm': return pad2(t.getMonthValue());
            case 'd': return pad2(t.getDayOfMonth());
            case 'e': return Integer.toString(t.getDayOfMonth());
            case 'R': return timeField('H', t) + ":" + timeField('M', t);
            case 'T': return timeField('H', t) + ":" + timeField('M', t) + ":" + timeField('S', t);
            case 'r': return timeField('I', t) + ":" + timeField('M', t) + ":" + timeField('S', t) + " "
                    + timeField('p', t).toUpperCase();
            case 'D': return timeField('m', t) + "/" + timeField('d', t) + "/" + timeField('y', t);
            case 'F': return timeField('Y', t) + "-" + timeField('m', t) + "-" + timeField('d', t);
            case 'c': return timeField('a', t) + " " + timeField('b', t) + " " + timeField('d', t) + " "
                    + timeField('T', t) + " " + timeField('Z', t) + " " + timeField('Y', t);
            default: throw new UnknownFormatConversionException("t" + c);
        }
    }

    private static String pad2(int v) {
        return pad(v, 2);
    }

    private static String pad(int v, int width) {
        String digits = Integer.toString(v);
        StringBuilder sb = new StringBuilder();
        for (int k = digits.length(); k < width; k++) sb.append('0');
        return sb.append(digits).toString();
    }

    private static String sign(boolean negative, String digits, boolean plus, boolean space) {
        if (negative) return "-" + digits;
        if (plus) return "+" + digits;
        if (space) return " " + digits;
        return digits;
    }

    // Inserts a comma between each group of three digits of a string of digits.
    private static String group(String digits) {
        StringBuilder sb = new StringBuilder();
        int len = digits.length();
        for (int k = 0; k < len; k++) {
            if (k > 0 && (len - k) % 3 == 0) sb.append(',');
            sb.append(digits.charAt(k));
        }
        return sb.toString();
    }
}
