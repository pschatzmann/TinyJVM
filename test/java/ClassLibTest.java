import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.Iterator;
import java.util.List;
import java.util.Map;

public class ClassLibTest {
    public static void main(String[] args) {
        // ---- ArrayList ----
        ArrayList<Integer> list = new ArrayList<Integer>();
        for (int i = 0; i < 20; i++) list.add(i * i);
        System.out.println(list.size());
        System.out.println(list.get(7).intValue());
        list.remove(Integer.valueOf(4));
        list.remove(0);
        System.out.println(list.size() + " " + list.contains(16) + " " + list.contains(4));

        List<String> names = new ArrayList<String>();
        names.add("b");
        names.add("a");
        names.add(1, "c");
        System.out.println(names);
        System.out.println(names.indexOf("a") + " " + names.set(0, "z") + " " + names);
        names.remove("c");
        System.out.println(names + " " + names.isEmpty());

        int sum = 0;
        for (int v : list) sum += v;
        System.out.println("sum " + sum);

        Iterator<Integer> it = list.iterator();
        int first = it.next();
        System.out.println("first " + first);

        try {
            list.get(100);
        } catch (IndexOutOfBoundsException e) {
            System.out.println("index error");
        }

        // ---- HashMap ----
        Map<String, Integer> map = new HashMap<String, Integer>();
        for (int i = 0; i < 40; i++) map.put("key" + i, i);
        System.out.println(map.size());
        System.out.println(map.get("key17") + " " + map.get("missing") + " " + map.containsKey("key39"));
        map.put("key17", 1700);
        System.out.println(map.get("key17") + " " + map.size());
        System.out.println(map.remove("key0") + " " + map.remove("key0") + " " + map.size());
        System.out.println(map.getOrDefault("nope", -1) + " " + map.getOrDefault("key5", -1));
        map.put(null, 99);
        System.out.println(map.get(null));
        map.clear();
        System.out.println(map.isEmpty() + " " + map.size());

        // ---- Arrays ----
        int[] values = {5, 3, 9, 1, 7, 3};
        Arrays.sort(values);
        System.out.println(Arrays.toString(values));
        int[] filled = new int[3];
        Arrays.fill(filled, 8);
        System.out.println(Arrays.toString(filled) + " " + Arrays.equals(filled, new int[] {8, 8, 8}));

        // ---- wrappers ----
        System.out.println(Integer.parseInt("-123") + 1);
        System.out.println(Integer.parseInt("+77") + " " + Integer.MAX_VALUE + " " + Integer.MIN_VALUE);
        try {
            Integer.parseInt("12x");
        } catch (NumberFormatException e) {
            System.out.println("bad number");
        }
        Integer boxed = Integer.valueOf(42);
        System.out.println(boxed.hashCode() + " " + boxed.equals(42) + " " + boxed.compareTo(7));
        System.out.println(Long.valueOf(1234567890123L).longValue() + 1L);
        System.out.println(Boolean.valueOf(true).booleanValue() + " " + Boolean.FALSE);
        System.out.println(Character.isDigit('7') + " " + Character.isLetter('!') + " "
                + Character.toUpperCase('q') + " " + Character.isWhitespace(' '));
    }
}
