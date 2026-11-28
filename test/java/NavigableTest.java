import java.util.Map;
import java.util.NavigableMap;
import java.util.NavigableSet;
import java.util.TreeMap;
import java.util.TreeSet;

// NavigableMap and NavigableSet: the entries closest to a key, and the range views.
public class NavigableTest {
    public static void main(String[] args) {
        NavigableMap<Integer, String> map = new TreeMap<Integer, String>();
        for (int k : new int[] {10, 20, 30, 40}) map.put(k, "v" + k);
        System.out.println(map.lowerKey(20) + " " + map.lowerKey(10) + " " + map.lowerKey(25));
        System.out.println(map.floorKey(20) + " " + map.floorKey(25) + " " + map.floorKey(5));
        System.out.println(map.ceilingKey(20) + " " + map.ceilingKey(25) + " " + map.ceilingKey(45));
        System.out.println(map.higherKey(20) + " " + map.higherKey(40) + " " + map.higherKey(15));
        System.out.println(map.floorEntry(35).getKey() + "=" + map.floorEntry(35).getValue());
        System.out.println(map.ceilingEntry(35));
        System.out.println(map.firstEntry() + " " + map.lastEntry().getValue());
        System.out.println(map.headMap(30, true).keySet() + " " + map.headMap(30, false).keySet());
        System.out.println(map.tailMap(20, false).keySet() + " " + map.tailMap(20, true).keySet());
        System.out.println(map.subMap(10, false, 40, true).keySet());
        System.out.println(map.descendingMap().keySet() + " " + map.descendingKeySet());
        System.out.println(map.navigableKeySet());

        Map.Entry<Integer, String> first = map.pollFirstEntry();
        System.out.println(first.getKey() + " " + map.size() + " " + map.pollLastEntry().getKey() + " " + map.size());

        NavigableSet<String> words = new TreeSet<String>();
        for (String w : new String[] {"pear", "apple", "fig", "kiwi"}) words.add(w);
        System.out.println(words.lower("fig") + " " + words.floor("grape") + " " + words.ceiling("grape")
                + " " + words.higher("kiwi"));
        System.out.println(words.headSet("fig", true) + " " + words.tailSet("fig", false));
        System.out.println(words.subSet("b", true, "pear", true) + " " + words.descendingSet());
        System.out.println(words.pollFirst() + " " + words.pollLast() + " " + words.size());

        NavigableMap<String, Integer> reversed = new TreeMap<String, Integer>(
                java.util.Collections.reverseOrder());
        reversed.put("a", 1);
        reversed.put("c", 3);
        System.out.println(reversed.firstKey() + " " + reversed.floorKey("b") + " " + reversed.lowerKey("b"));
    }
}
