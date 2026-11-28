import com.google.common.base.CaseFormat;
import com.google.common.base.CharMatcher;
import com.google.common.base.Joiner;
import com.google.common.base.Splitter;
import com.google.common.base.Strings;
import com.google.common.base.Ascii;
import com.google.common.primitives.Ints;
import java.util.Arrays;
import java.util.Map;

public class GuavaStringTest {
    public static void main(String[] args) {
        System.out.println(Joiner.on(", ").join("a", "b", "c"));
        System.out.println(Joiner.on('|').skipNulls().join(Arrays.asList("x", null, "y")));
        System.out.println(Joiner.on("&").useForNull("-").join(Arrays.asList("p", null)));
        System.out.println(Joiner.on(';').withKeyValueSeparator("=").join(ImmutableMapFor()));

        System.out.println(Splitter.on(',').trimResults().omitEmptyStrings().split(" a, ,b ,c "));
        System.out.println(Splitter.on('=').limit(2).splitToList("k=v=w"));
        System.out.println(Splitter.fixedLength(3).split("abcdefgh"));
        System.out.println(Splitter.on(',').withKeyValueSeparator(':').split("a:1,b:2"));

        System.out.println(Strings.padStart("7", 3, '0') + " " + Strings.padEnd("ab", 4, '.') + "|");
        System.out.println(Strings.repeat("ab", 3) + " " + Strings.isNullOrEmpty("") + " " + Strings.nullToEmpty(null).length());
        System.out.println(Strings.commonPrefix("interview", "internet") + " " + Strings.commonSuffix("running", "jogging"));

        System.out.println(CharMatcher.digit().retainFrom("a1b22c333") + " " + CharMatcher.whitespace().collapseFrom("a   b\t\tc", ' '));
        System.out.println(CharMatcher.anyOf("aeiou").countIn("education") + " " + CharMatcher.is('x').removeFrom("xaxbx"));
        System.out.println(CharMatcher.ascii().matchesAllOf("plain") + " " + CharMatcher.javaUpperCase().indexIn("abcDef"));

        System.out.println(CaseFormat.UPPER_UNDERSCORE.to(CaseFormat.LOWER_CAMEL, "MAX_BUFFER_SIZE"));
        System.out.println(CaseFormat.LOWER_CAMEL.to(CaseFormat.LOWER_HYPHEN, "fooBarBaz"));
        System.out.println(Ascii.toUpperCase("mixed Case") + " " + Ascii.truncate("abcdefgh", 5, "..."));

        System.out.println(Ints.max(4, 9, 2) + " " + Ints.join("-", 1, 2, 3) + " " + Ints.indexOf(new int[] {5, 6, 7}, 6));
        System.out.println(Ints.tryParse("12x") + " " + Ints.tryParse("-17") + " " + Ints.asList(3, 1).size());
    }

    private static Map<String, Integer> ImmutableMapFor() {
        java.util.LinkedHashMap<String, Integer> m = new java.util.LinkedHashMap<String, Integer>();
        m.put("one", 1);
        m.put("two", 2);
        return m;
    }
}
