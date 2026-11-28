package java.text;

import java.util.ArrayList;
import java.util.List;

// Chooses a text by a number: "0#none|1#one|1<many" (the limits are inclusive with '#' and
// exclusive with '<').
/**
 * Formats a number by choosing a string from a list of ranges.
 */
public class ChoiceFormat extends NumberFormat {
    private double[] limits;
    private boolean[] exclusive;   // '<' limits: the number must be greater than the limit
    private String[] formats;

    public ChoiceFormat(String newPattern) {
        applyPattern(newPattern);
    }

    public ChoiceFormat(double[] limits, String[] formats) {
        this.limits = limits.clone();
        this.formats = formats.clone();
        this.exclusive = new boolean[limits.length];
    }

    public void applyPattern(String newPattern) {
        List<Double> lim = new ArrayList<Double>();
        List<Boolean> excl = new ArrayList<Boolean>();
        List<String> texts = new ArrayList<String>();
        for (String segment : newPattern.split("\\|")) {
            int sep = -1;
            for (int i = 0; i < segment.length(); i++) {
                char c = segment.charAt(i);
                if (c == '#' || c == '<' || c == '≤') {
                    sep = i;
                    break;
                }
            }
            if (sep < 0) throw new IllegalArgumentException("Each interval must contain a limit and a separator");
            String num = segment.substring(0, sep).trim();
            double v = num.equals("∞") ? Double.POSITIVE_INFINITY
                    : num.equals("-∞") ? Double.NEGATIVE_INFINITY : Double.parseDouble(num);
            lim.add(v);
            excl.add(segment.charAt(sep) == '<');
            texts.add(segment.substring(sep + 1));
        }
        limits = new double[lim.size()];
        formats = new String[texts.size()];
        exclusive = new boolean[limits.length];
        for (int i = 0; i < limits.length; i++) {
            limits[i] = lim.get(i);
            exclusive[i] = excl.get(i);
            formats[i] = texts.get(i);
        }
    }

    public String toPattern() {
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < limits.length; i++) {
            if (i > 0) sb.append('|');
            sb.append(limits[i]).append(exclusive[i] ? '<' : '#').append(formats[i]);
        }
        return sb.toString();
    }

    public StringBuffer format(double number, StringBuffer toAppendTo, FieldPosition status) {
        // The chosen interval is the last one whose limit the number has reached.
        int i = 0;
        while (i < limits.length && (exclusive[i] ? number > limits[i] : number >= limits[i])) i++;
        if (i > 0) i--;
        return toAppendTo.append(formats[i]);
    }

    public StringBuffer format(long number, StringBuffer toAppendTo, FieldPosition status) {
        return format((double) number, toAppendTo, status);
    }

    public Number parse(String text, ParsePosition pos) {
        for (int i = 0; i < formats.length; i++) {
            if (text.startsWith(formats[i], pos.getIndex())) {
                pos.setIndex(pos.getIndex() + formats[i].length());
                return limits[i];
            }
        }
        pos.setErrorIndex(pos.getIndex());
        return Double.NaN;
    }
}
