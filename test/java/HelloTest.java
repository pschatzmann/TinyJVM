public class HelloTest {
    public static void main(String[] args) {
        System.out.println("Hello, TinyJVM!");
        System.out.println(42);
        System.out.println(-7L);
        System.out.println(true);
        System.out.println('x');
        System.out.println(1.5f);
        System.out.println(2.25);
        String s = "abc" + 1 + 'z' + true;
        System.out.println(s);
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < 5; i++) {
            sb.append(i).append(',');
        }
        sb.append("end");
        System.out.println(sb.toString());
        System.out.println(sb.length());
        System.out.print("no newline");
        System.out.println();
        System.out.println((String) null);
    }
}
