package java.text;

import java.util.CivilTime;
import java.util.Date;
import java.util.Locale;

// Formats and parses dates with a pattern made of the letters y, M, d, E, H, h, m, s, S, a and
// z, quoted text in single quotes, and other characters as literals. English names only.
/**
 * Formats and parses dates with a pattern, such as "yyyy-MM-dd".
 */
public class SimpleDateFormat extends DateFormat {
    private static final String[] DAYS = {"Monday", "Tuesday", "Wednesday", "Thursday", "Friday", "Saturday",
            "Sunday"};
    private static final String[] MONTHS = {"January", "February", "March", "April", "May", "June", "July",
            "August", "September", "October", "November", "December"};
    private final String pattern;

    public SimpleDateFormat(String pattern) {
        this(pattern, Locale.US);
    }

    public SimpleDateFormat(String pattern, Locale locale) {
        if (pattern == null) throw new NullPointerException("pattern");
        this.pattern = pattern;
    }

    public String toPattern() {
        return pattern;
    }

    // The calendar fields of the date in this format's zone (see CivilTime for their order).
    private int[] fieldsOf(Date date) {
        return CivilTime.fields(date.getTime(), zone.getOffset(date.getTime()));
    }

    public StringBuffer format(Date date, StringBuffer out, FieldPosition pos) {
        int[] t = fieldsOf(date);
        int i = 0;
        boolean quoted = false;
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
            if (quoted || !isField(c)) {
                out.append(c);
                i++;
                continue;
            }
            int run = 1;
            while (i + run < pattern.length() && pattern.charAt(i + run) == c) run++;
            appendField(out, c, run, t);
            i += run;
        }
        return out;
    }

    private static boolean isField(char c) {
        return "yMdEHhmsSaz".indexOf(c) >= 0;
    }

    private void appendField(StringBuffer out, char c, int run, int[] t) {
        // t: year, month (1-12), day, hour, minute, second, millisecond, day of week (SUNDAY = 1), day of year.
        int hour12 = t[3] % 12 == 0 ? 12 : t[3] % 12;
        int dayIndex = (t[7] + 5) % 7;  // DAYS starts with Monday
        switch (c) {
            case 'y': pad(out, run == 2 ? t[0] % 100 : t[0], run == 2 ? 2 : run); break;
            case 'M': if (run >= 3) out.append(run >= 4 ? MONTHS[t[1] - 1] : MONTHS[t[1] - 1].substring(0, 3)); else pad(out, t[1], run); break;
            case 'd': pad(out, t[2], run); break;
            case 'E': out.append(run >= 4 ? DAYS[dayIndex] : DAYS[dayIndex].substring(0, 3)); break;
            case 'H': pad(out, t[3], run); break;
            case 'h': pad(out, hour12, run); break;
            case 'm': pad(out, t[4], run); break;
            case 's': pad(out, t[5], run); break;
            case 'S': pad(out, t[6], run); break;
            case 'a': out.append(t[3] < 12 ? "AM" : "PM"); break;
            case 'z': out.append(zone.getID()); break;
            default: break;
        }
    }

    private static void pad(StringBuffer out, int value, int width) {
        String digits = Integer.toString(value);
        for (int k = digits.length(); k < width; k++) out.append('0');
        out.append(digits);
    }

    // Parses the date at the position. Fields missing from the pattern are the epoch's.
    public Date parse(String text, ParsePosition pos) {
        int[] f = {1970, 1, 1, 0, 0, 0, 0};   // year, month, day, hour, minute, second, millisecond
        boolean pm = false, hasAmPm = false;
        int i = pos.getIndex();
        int p = 0;
        boolean quoted = false;
        while (p < pattern.length()) {
            char c = pattern.charAt(p);
            if (c == '\'') {
                if (p + 1 < pattern.length() && pattern.charAt(p + 1) == '\'') {
                    if (i >= text.length() || text.charAt(i) != '\'') return fail(pos, i);
                    i++;
                    p += 2;
                    continue;
                }
                quoted = !quoted;
                p++;
                continue;
            }
            if (quoted || !isField(c)) {
                if (i >= text.length() || text.charAt(i) != c) return fail(pos, i);
                i++;
                p++;
                continue;
            }
            int run = 1;
            while (p + run < pattern.length() && pattern.charAt(p + run) == c) run++;
            p += run;
            if (c == 'M' && run >= 3) {
                int found = -1;
                for (int m = 0; m < 12 && found < 0; m++) {
                    String full = MONTHS[m];
                    String name = text.regionMatches(true, i, full, 0, full.length()) ? full : MONTHS[m].substring(0, 3);
                    if (text.regionMatches(true, i, name, 0, name.length())) {
                        found = m;
                        i += name.length();
                    }
                }
                if (found < 0) return fail(pos, i);
                f[1] = found + 1;
                continue;
            }
            if (c == 'E') {
                int found = -1;
                for (int d = 0; d < 7 && found < 0; d++) {
                    String name = run >= 4 ? DAYS[d] : DAYS[d].substring(0, 3);
                    if (text.regionMatches(true, i, name, 0, name.length())) {
                        found = d;
                        i += name.length();
                    }
                }
                if (found < 0) return fail(pos, i);
                continue;
            }
            if (c == 'a') {
                if (text.regionMatches(true, i, "PM", 0, 2)) pm = true;
                else if (!text.regionMatches(true, i, "AM", 0, 2)) return fail(pos, i);
                hasAmPm = true;
                i += 2;
                continue;
            }
            if (c == 'z') {
                while (i < text.length() && Character.isLetter(text.charAt(i))) i++;
                continue;
            }
            // Numeric field: y may take 4 digits, the others at most the pattern's width.
            int max = c == 'y' && run != 2 ? 9 : (run >= 2 ? run : 9);
            if (c == 'y' && run == 2) max = 2;
            int start = i;
            int value = 0;
            while (i < text.length() && i - start < max && Character.isDigit(text.charAt(i))) {
                value = value * 10 + (text.charAt(i) - '0');
                i++;
            }
            if (i == start) return fail(pos, i);
            switch (c) {
                case 'y': f[0] = run == 2 ? 2000 + value : value; break;
                case 'M': f[1] = value; break;
                case 'd': f[2] = value; break;
                case 'H': case 'h': f[3] = value; break;
                case 'm': f[4] = value; break;
                case 's': f[5] = value; break;
                case 'S': f[6] = value; break;
                default: break;
            }
        }
        if (hasAmPm) {
            if (f[3] == 12) f[3] = 0;
            if (pm) f[3] += 12;
        }
        // Lenient, as the JDK's default: a month past 12 or a day past the month's end is carried over.
        long year = f[0] + CivilTime.floorDiv(f[1] - 1, 12);
        int month = CivilTime.floorMod(f[1] - 1, 12) + 1;
        pos.setIndex(i);
        return new Date(CivilTime.toMillis(year, month, f[2], f[3], f[4], f[5], f[6], zone.getRawOffset()));
    }

    private static Date fail(ParsePosition pos, int at) {
        pos.setErrorIndex(at);
        return null;
    }
}
