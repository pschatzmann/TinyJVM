import org.apache.commons.lang3.ArrayUtils;
import org.apache.commons.lang3.BooleanUtils;
import org.apache.commons.lang3.StringUtils;
import org.apache.commons.lang3.math.NumberUtils;

public class LangTest {
    public static void main(String[] args) {
        System.out.println(StringUtils.capitalize("tiny jvm"));
        System.out.println(StringUtils.reverse("stressed"));
        System.out.println(StringUtils.isBlank("  ") + " " + StringUtils.isEmpty("") + " " + StringUtils.isNotBlank("x"));
        System.out.println(StringUtils.leftPad("42", 6, '0') + " " + StringUtils.rightPad("ab", 5, '.') + "|");
        System.out.println(StringUtils.abbreviate("The quick brown fox", 10));
        System.out.println(StringUtils.join(new String[] {"a", "b", "c"}, "-"));
        System.out.println(StringUtils.repeat("ab", 3) + " " + StringUtils.countMatches("banana", "an"));
        System.out.println(StringUtils.substringBetween("x[abc]y", "[", "]") + " " + StringUtils.strip("  hi  "));
        System.out.println(StringUtils.center("mid", 9, '*') + " " + StringUtils.defaultIfEmpty("", "dflt"));
        System.out.println(StringUtils.difference("abcde", "abxyz") + " " + StringUtils.getLevenshteinDistance("kitten", "sitting"));
        int[] arr = {3, 1, 2};
        System.out.println(ArrayUtils.toString(ArrayUtils.add(arr, 9)) + " " + ArrayUtils.contains(arr, 2));
        System.out.println(ArrayUtils.indexOf(arr, 1) + " " + ArrayUtils.isEmpty(new int[0]));
        System.out.println(NumberUtils.toInt("12x", -1) + " " + NumberUtils.max(4, 9, 2) + " " + NumberUtils.isCreatable("1.5e3"));
        System.out.println(BooleanUtils.toStringYesNo(true) + " " + BooleanUtils.toBoolean("on"));
    }
}
