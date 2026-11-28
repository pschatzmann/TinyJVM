import java.util.Arrays;
import java.util.List;
import org.apache.commons.lang3.BooleanUtils;
import org.apache.commons.lang3.CharUtils;
import org.apache.commons.lang3.ClassUtils;
import org.apache.commons.lang3.ArrayUtils;
import org.apache.commons.lang3.EnumUtils;
import org.apache.commons.lang3.ObjectUtils;
import org.apache.commons.lang3.Range;
import org.apache.commons.lang3.StringEscapeUtils;
import org.apache.commons.lang3.StringUtils;
import org.apache.commons.lang3.Validate;
import org.apache.commons.lang3.builder.CompareToBuilder;
import org.apache.commons.lang3.builder.EqualsBuilder;
import org.apache.commons.lang3.builder.HashCodeBuilder;
import org.apache.commons.lang3.builder.ToStringBuilder;
import org.apache.commons.lang3.builder.ToStringStyle;
import org.apache.commons.lang3.math.Fraction;
import org.apache.commons.lang3.tuple.ImmutablePair;
import org.apache.commons.lang3.tuple.Triple;
import org.apache.commons.lang3.text.WordUtils;

public class LangFullTest {
    enum Size { SMALL, MEDIUM, LARGE }

    static class Point {
        final int x;
        final int y;
        final String label;

        Point(int x, int y, String label) {
            this.x = x;
            this.y = y;
            this.label = label;
        }

        @Override
        public boolean equals(Object o) {
            if (!(o instanceof Point)) return false;
            Point p = (Point) o;
            return new EqualsBuilder().append(x, p.x).append(y, p.y).append(label, p.label).isEquals();
        }

        @Override
        public int hashCode() {
            return new HashCodeBuilder(17, 37).append(x).append(y).append(label).toHashCode();
        }

        @Override
        public String toString() {
            return new ToStringBuilder(this, ToStringStyle.SHORT_PREFIX_STYLE)
                    .append("x", x).append("y", y).append("label", label).toString();
        }
    }

    public static void main(String[] args) {
        System.out.println(StringUtils.splitByCharacterTypeCamelCase("parseHTTPResponse2Go").length + " "
                + Arrays.toString(StringUtils.splitByCharacterTypeCamelCase("parseHTTPResponse2Go")));
        System.out.println(StringUtils.swapCase("Hello World 42") + " " + StringUtils.uncapitalize("Tiny"));
        System.out.println(StringUtils.wrap("core", "**") + " " + StringUtils.chomp("line\n") + "|");
        System.out.println(StringUtils.indexOfAny("zzabyycdxx", 'b', 'y') + " " + StringUtils.containsIgnoreCase("ABCdef", "cde"));
        System.out.println(StringUtils.replaceEach("the cat sat", new String[] {"cat", "sat"}, new String[] {"dog", "ran"}));
        System.out.println(Arrays.toString(StringUtils.split("a,,b,c", ',')) + " " + StringUtils.truncate("abcdefgh", 3, 4));
        System.out.println(StringUtils.ordinalIndexOf("aabaabaa", "ab", 2) + " " + StringUtils.getCommonPrefix("interview", "internet", "interval"));
        System.out.println(StringUtils.isNumeric("12345") + " " + StringUtils.isAlphanumericSpace("ab 12") + " " + StringUtils.capitalize(null));
        System.out.println(StringUtils.removeEnd("file.txt", ".txt") + " " + StringUtils.normalizeSpace("  a   b  ") + "|");
        System.out.println(StringUtils.rotate("abcdef", 2) + " " + StringUtils.overlay("abcdef", "ZZ", 1, 3));

        Integer[] boxed = ArrayUtils.toObject(new int[] {5, 6, 7});
        System.out.println(Arrays.toString(boxed) + " " + ArrayUtils.toString(ArrayUtils.removeElement(new int[] {1, 2, 1}, 1)));
        int[] nums = {1, 2, 3, 4, 5};
        ArrayUtils.reverse(nums);
        System.out.println(Arrays.toString(nums) + " " + Arrays.toString(ArrayUtils.subarray(nums, 1, 3)));
        System.out.println(Arrays.toString(ArrayUtils.addAll(new String[] {"x"}, "y", "z")) + " " + ArrayUtils.lastIndexOf(nums, 4));

        System.out.println(EnumUtils.getEnum(Size.class, "MEDIUM") + " " + EnumUtils.isValidEnum(Size.class, "HUGE"));
        System.out.println(EnumUtils.getEnumList(Size.class) + " " + EnumUtils.getEnumMap(Size.class).keySet());

        System.out.println(ClassUtils.getShortClassName(java.util.Map.Entry.class) + " " + ClassUtils.getPackageName(String.class));
        System.out.println(ClassUtils.isAssignable(Integer.class, Number.class) + " " + ClassUtils.getAllInterfaces(Point.class).size());

        System.out.println(CharUtils.toIntValue('7') + " " + CharUtils.isAsciiAlphanumeric('_') + " " + CharUtils.unicodeEscaped('A'));
        System.out.println(BooleanUtils.xor(new boolean[] {true, false}) + " " + BooleanUtils.toInteger(true) + " " + BooleanUtils.negate(Boolean.FALSE));
        System.out.println(ObjectUtils.firstNonNull(null, "second", "third") + " " + ObjectUtils.defaultIfNull(null, 7) + " " + ObjectUtils.max(3, 9, 4));

        Range<Integer> r = Range.between(10, 20);
        System.out.println(r + " " + r.contains(15) + " " + r.isAfter(5) + " " + r.fit(42) + " " + r.intersectionWith(Range.between(15, 30)));

        ImmutablePair<String, Integer> pair = ImmutablePair.of("answer", 42);
        System.out.println(pair + " " + pair.getLeft() + " " + Triple.of(1, "two", 3.0));

        Point p1 = new Point(1, 2, "a");
        Point p2 = new Point(1, 2, "a");
        System.out.println(p1.equals(p2) + " " + (p1.hashCode() == p2.hashCode()) + " " + p1);
        System.out.println(new CompareToBuilder().append(3, 5).append("b", "a").toComparison());
        System.out.println(new HashCodeBuilder().append(new int[] {1, 2}).toHashCode());

        System.out.println(Fraction.getFraction(6, 8).reduce() + " " + Fraction.getFraction("3 1/4").doubleValue());
        System.out.println(StringEscapeUtils.escapeJava("tab\there \"q\"") + " " + StringEscapeUtils.unescapeJava("a\\nb"));
        System.out.println(StringEscapeUtils.escapeHtml4("<a & b>") + " " + StringEscapeUtils.escapeCsv("x,y"));
        System.out.println(WordUtils.capitalizeFully("hELLO wORLD") + " " + WordUtils.initials("Tiny Java VM"));

        try {
            Validate.isTrue(false, "value %d too small", 3);
        } catch (IllegalArgumentException e) {
            System.out.println("validate " + e.getMessage());
        }
        try {
            Validate.notEmpty("", "name required");
        } catch (IllegalArgumentException e) {
            System.out.println("validate " + e.getMessage());
        }
    }

    static class ArrayList2 extends java.util.ArrayList<String> implements java.io.Serializable, Cloneable {
    }
}
