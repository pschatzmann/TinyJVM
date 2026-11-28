public class StringApiTest {
    public static void main(String[] args) {
        String s = "Hello, World";
        System.out.println(s.substring(7) + "|" + s.substring(0, 5) + "|" + s.substring(12) + "|");
        System.out.println(s.indexOf('o') + " " + s.indexOf('o', 5) + " " + s.indexOf('z') + " " + s.indexOf(-1 + 'H'));
        System.out.println(s.indexOf("World") + " " + s.indexOf("o", 5) + " " + s.indexOf("") + " " + s.indexOf("xyz"));
        System.out.println(s.lastIndexOf('o') + " " + s.lastIndexOf('o', 7) + " " + s.lastIndexOf("l") + " " + s.lastIndexOf("l", 2));
        System.out.println(s.startsWith("Hell") + " " + s.startsWith("ell", 1) + " " + s.endsWith("World") + " " + s.endsWith("x"));
        System.out.println("apple".compareTo("banana") + " " + "b".compareTo("a") + " " + "abc".compareTo("abcd") + " " + "x".compareTo("x"));
        System.out.println("HeLLo".equalsIgnoreCase("hello") + " " + "a".equalsIgnoreCase("ab"));
        System.out.println("apple".compareToIgnoreCase("APPLE") + " " + "B".compareToIgnoreCase("a"));
        System.out.println("[" + "  trim me \t\n".trim() + "]");
        System.out.println("mixed Case".toUpperCase() + " " + "MIXED Case".toLowerCase());
        System.out.println("banana".replace('a', 'o') + " " + "banana".replace("an", "AN") + " " + "aaa".replace("", "-"));
        System.out.println("contains " + s.contains("lo, W") + " " + s.contains("nope"));
        String[] parts = "a,b,,c,,".split(",");
        System.out.println(parts.length + " " + parts[0] + parts[1] + parts[2] + parts[3]);
        System.out.println("no-delim".split(",").length + " " + "".split(",").length);
        System.out.println(String.join("-", "x", "y", "z") + " " + String.join("/", new String[] {"p", "q"}));
        char[] chars = "stack".toCharArray();
        System.out.println(chars.length + " " + chars[0] + " " + String.valueOf(chars) + " " + new String(chars, 1, 3));
        System.out.println("héllo".getBytes().length + " " + "abc".getBytes()[1]);
        String a = new String("same");
        System.out.println((a.intern() == "same") + " " + (a == "same") + " " + "same".intern().equals(a));
        System.out.println(String.valueOf(2.5) + " " + String.valueOf(1.0f) + " " + "xyz".codePointAt(1));
        System.out.println(new String(new char[] {'o', 'k'}) + " " + String.valueOf(new char[] {'a', 'b', 'c'}, 1, 2));
        System.out.println(new String("é-bytes".getBytes()));
        try {
            s.substring(20);
        } catch (StringIndexOutOfBoundsException e) {
            System.out.println("substring out of range");
        }
        try {
            s.substring(5, 2);
        } catch (IndexOutOfBoundsException e) {
            System.out.println("bad range");
        }
    }
}
