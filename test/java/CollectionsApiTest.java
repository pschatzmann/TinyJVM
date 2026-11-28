import java.util.ArrayList;
import java.util.Arrays;
import java.util.BitSet;
import java.util.Collection;
import java.util.Collections;
import java.util.Comparator;
import java.util.ConcurrentModificationException;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Hashtable;
import java.util.Iterator;
import java.util.LinkedHashMap;
import java.util.LinkedList;
import java.util.List;
import java.util.ListIterator;
import java.util.Map;
import java.util.NoSuchElementException;
import java.util.Set;
import java.util.SortedMap;
import java.util.Stack;
import java.util.TreeMap;
import java.util.TreeSet;
import java.util.Vector;

public class CollectionsApiTest {
    static class Person {
        final String name;
        final int age;

        Person(String name, int age) {
            this.name = name;
            this.age = age;
        }

        public String toString() { return name + "(" + age + ")"; }
    }

    public static void main(String[] args) {
        // Lists
        List<Integer> nums = new ArrayList<Integer>(Arrays.asList(5, 3, 8, 1, 9, 2));
        Collections.sort(nums);
        System.out.println(nums);
        Collections.reverse(nums);
        System.out.println(nums + " " + Collections.max(nums) + " " + Collections.min(nums));
        System.out.println(Collections.frequency(Arrays.asList(1, 2, 1, 1), 1) + " " + Collections.nCopies(3, "ab"));
        nums.sort(new Comparator<Integer>() {
            public int compare(Integer a, Integer b) { return a % 3 - b % 3; }
        });
        System.out.println(nums);
        nums.removeIf(new java.util.function.Predicate<Integer>() {
            public boolean test(Integer v) { return v % 2 == 0; }
        });
        System.out.println(nums + " " + nums.indexOf(9) + " " + nums.contains(4));
        List<String> unmod = Collections.unmodifiableList(new ArrayList<String>(Arrays.asList("x", "y")));
        try {
            unmod.add("z");
        } catch (UnsupportedOperationException e) {
            System.out.println("unmodifiable");
        }

        LinkedList<String> ll = new LinkedList<String>();
        ll.add("b");
        ll.addFirst("a");
        ll.addLast("c");
        System.out.println(ll + " " + ll.getFirst() + ll.getLast() + " " + ll.removeFirst() + " " + ll.size());

        Iterator<String> it = ll.iterator();
        while (it.hasNext()) {
            if (it.next().equals("b")) it.remove();
        }
        System.out.println(ll);
        try {
            List<Integer> backing = new ArrayList<Integer>(Arrays.asList(1, 2, 3));
            for (Integer v : backing) {
                if (v == 2) backing.remove(v);
            }
            System.out.println("no cme");
        } catch (ConcurrentModificationException e) {
            System.out.println("concurrent modification");
        }

        ListIterator<Integer> li = new ArrayList<Integer>(Arrays.asList(10, 20)).listIterator();
        System.out.println(li.next() + " " + li.nextIndex() + " " + li.hasPrevious());

        // Sets
        Set<String> hs = new HashSet<String>();
        hs.add("one");
        hs.add("two");
        hs.add("one");
        System.out.println(hs.size() + " " + hs.contains("two") + " " + hs.remove("three"));
        TreeSet<Integer> ts = new TreeSet<Integer>(Arrays.asList(42, 7, 19, 7));
        System.out.println(ts + " " + ts.first() + " " + ts.last() + " " + ts.headSet(19));

        // Maps
        Map<String, Integer> hm = new HashMap<String, Integer>();
        hm.put("a", 1);
        hm.merge("a", 10, new java.util.function.BiFunction<Integer, Integer, Integer>() {
            public Integer apply(Integer x, Integer y) { return x + y; }
        });
        hm.computeIfAbsent("b", new java.util.function.Function<String, Integer>() {
            public Integer apply(String k) { return k.length() * 100; }
        });
        hm.putIfAbsent("b", -1);
        System.out.println(hm.get("a") + " " + hm.get("b") + " " + hm.getOrDefault("zz", 7));
        Map<String, Integer> lhm = new LinkedHashMap<String, Integer>();
        lhm.put("z", 1);
        lhm.put("m", 2);
        lhm.put("a", 3);
        System.out.println(lhm + " " + lhm.keySet() + " " + lhm.values());
        TreeMap<String, Integer> tm = new TreeMap<String, Integer>(lhm);
        SortedMap<String, Integer> tail = tm.tailMap("m");
        System.out.println(tm + " " + tm.firstKey() + " " + tail);

        // Other collections
        Stack<Integer> st = new Stack<Integer>();
        st.push(1);
        st.push(2);
        System.out.println(st.peek() + " " + st.pop() + " " + st.size() + " " + st.empty());
        Vector<String> v = new Vector<String>();
        v.add("p");
        v.add(0, "q");
        System.out.println(v + " " + v.elementAt(1));
        Hashtable<String, String> ht = new Hashtable<String, String>();
        ht.put("k", "v");
        System.out.println(ht.get("k") + " " + ht.containsKey("x"));
        BitSet bits = new BitSet();
        bits.set(1);
        bits.set(5);
        bits.set(64);
        System.out.println(bits + " " + bits.cardinality() + " " + bits.nextSetBit(2) + " " + bits.length());

        // Comparators on objects
        List<Person> people = new ArrayList<Person>();
        people.add(new Person("Ann", 31));
        people.add(new Person("Bob", 25));
        people.add(new Person("Cid", 31));
        Collections.sort(people, new Comparator<Person>() {
            public int compare(Person a, Person b) {
                int byAge = b.age - a.age;
                return byAge != 0 ? byAge : a.name.compareTo(b.name);
            }
        });
        System.out.println(people);
        Comparator<Integer> rev = Collections.reverseOrder();
        System.out.println(rev.compare(1, 2) + " " + Arrays.toString(new Integer[] {3, 1, 2}));

        Object[] objs = new ArrayList<Object>(Arrays.asList("x", 1)).toArray();
        String[] strs = new ArrayList<String>(Arrays.asList("p", "q")).toArray(new String[0]);
        System.out.println(objs.length + " " + strs[1]);
        Integer[] boxed = {4, 2, 3};
        Arrays.sort(boxed);
        System.out.println(Arrays.toString(boxed) + " " + Arrays.asList(boxed).indexOf(3));
        try {
            new ArrayList<String>().iterator().next();
        } catch (NoSuchElementException e) {
            System.out.println("no such element");
        }
    }
}
