public class StringsTest {
    static String classify(String s) {
        switch (s) {
            case "apple": return "fruit";
            case "carrot": return "vegetable";
            default: return "unknown";
        }
    }

    public static void main(String[] args) {
        String a = "hello";
        String b = "hel" + "lo";
        System.out.println(a.equals(b));
        System.out.println(a == b);
        System.out.println(a.length() + " " + a.charAt(1) + " " + a.isEmpty());
        System.out.println(a.hashCode());
        System.out.println("".isEmpty());
        System.out.println(a.concat(" world"));
        System.out.println(String.valueOf(12345));
        System.out.println(String.valueOf(true) + String.valueOf('!'));
        System.out.println(String.valueOf(-9876543210L));
        System.out.println(classify("apple") + " " + classify("carrot") + " " + classify("rock"));

        String s = "";
        for (int i = 0; i < 10; i++) s += i;
        System.out.println(s);

        System.out.println("tab\tquote\"unicodeé".length());
        System.out.println("€ uro");
        System.out.println("Ünïcödé ok");

        StringBuilder sb = new StringBuilder();
        sb.append("x").append(3.5).append(-2L).append(false);
        System.out.println(sb.length() > 0);
    }
}
