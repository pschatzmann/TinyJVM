package java.text;

import java.util.Date;

// Builds messages from a pattern with numbered arguments: "{0} has {1,number,integer} items".
// Supported types: number (none, integer, currency, percent or a DecimalFormat pattern), date
// and time (short, medium, long, full or a SimpleDateFormat pattern), and choice. Quoted text
// is literal, and '' is a single quote.
/**
 * Formats messages with arguments inserted into a pattern.
 */
public class MessageFormat extends Format {
    private final String pattern;

    public MessageFormat(String pattern) {
        this.pattern = pattern;
    }

    public String toPattern() {
        return pattern;
    }

    public static String format(String pattern, Object... arguments) {
        return new MessageFormat(pattern).format(arguments);
    }

    public final String format(Object[] arguments) {
        return formatPattern(pattern, arguments);
    }

    public StringBuffer format(Object arguments, StringBuffer result, FieldPosition pos) {
        return result.append(formatPattern(pattern, (Object[]) arguments));
    }

    public Object parseObject(String source, ParsePosition pos) {
        throw new UnsupportedOperationException("MessageFormat.parse is not supported");
    }

    private static String formatPattern(String pattern, Object[] args) {
        StringBuilder out = new StringBuilder();
        boolean quoted = false;
        int i = 0;
        while (i < pattern.length()) {
            char c = pattern.charAt(i);
            if (c == '\'') {
                if (i + 1 < pattern.length() && pattern.charAt(i + 1) == '\'') {
                    out.append('\'');
                    i += 2;
                    continue;
                }
                quoted = !quoted;
                i++;
                continue;
            }
            if (quoted || c != '{') {
                out.append(c);
                i++;
                continue;
            }
            // {index[,type[,style]]}
            int close = findClose(pattern, i);
            String spec = pattern.substring(i + 1, close);
            i = close + 1;
            String[] parts = spec.split(",", 3);
            int index = Integer.parseInt(parts[0].trim());
            if (args == null || index >= args.length) {
                out.append('{').append(index).append('}');
                continue;
            }
            Object arg = args[index];
            String type = parts.length > 1 ? parts[1].trim() : "";
            String style = parts.length > 2 ? parts[2].trim() : "";
            out.append(argument(arg, type, style));
        }
        return out.toString();
    }

    private static int findClose(String pattern, int open) {
        int depth = 0;
        for (int i = open; i < pattern.length(); i++) {
            char c = pattern.charAt(i);
            if (c == '{') depth++;
            else if (c == '}' && --depth == 0) return i;
        }
        throw new IllegalArgumentException("Unmatched braces in the pattern");
    }

    private static String argument(Object arg, String type, String style) {
        if (arg == null) return "null";
        if (type.equals("number")) {
            NumberFormat f;
            if (style.equals("") || style.equals("number")) f = NumberFormat.getInstance();
            else if (style.equals("integer")) f = NumberFormat.getIntegerInstance();
            else if (style.equals("currency")) f = NumberFormat.getCurrencyInstance();
            else if (style.equals("percent")) f = NumberFormat.getPercentInstance();
            else f = new DecimalFormat(style);
            return f.format(arg);
        }
        if (type.equals("date") || type.equals("time")) {
            Date d = arg instanceof Date ? (Date) arg : new Date(((Number) arg).longValue());
            DateFormat f;
            if (style.equals("")) f = DateFormat.getDateInstance(DateFormat.DEFAULT, null);
            else if (style.equals("short")) f = DateFormat.getDateInstance(DateFormat.SHORT, null);
            else if (style.equals("long")) f = DateFormat.getDateInstance(DateFormat.LONG, null);
            else if (style.equals("full")) f = DateFormat.getDateInstance(DateFormat.FULL, null);
            else f = new SimpleDateFormat(style);
            if (type.equals("time")) f = DateFormat.getTimeInstance(DateFormat.DEFAULT, null);
            return f.format(d);
        }
        if (type.equals("choice")) {
            return new ChoiceFormat(style).format(((Number) arg).doubleValue());
        }
        return arg.toString();
    }
}
