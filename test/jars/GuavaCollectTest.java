import com.google.common.collect.ArrayListMultimap;
import com.google.common.collect.BiMap;
import com.google.common.collect.HashBiMap;
import com.google.common.collect.HashMultiset;
import com.google.common.collect.ImmutableList;
import com.google.common.collect.ImmutableMap;
import com.google.common.collect.ImmutableSet;
import com.google.common.collect.Iterables;
import com.google.common.collect.Lists;
import com.google.common.collect.Maps;
import com.google.common.collect.Multimap;
import com.google.common.collect.Multiset;
import com.google.common.collect.Ordering;
import com.google.common.collect.Range;
import com.google.common.collect.Sets;
import com.google.common.collect.Table;
import com.google.common.collect.HashBasedTable;
import java.util.List;
import java.util.Map;
import java.util.Set;

public class GuavaCollectTest {
    public static void main(String[] args) {
        ImmutableList<String> names = ImmutableList.of("delta", "alpha", "charlie", "bravo");
        System.out.println(names + " " + names.size() + " " + names.get(1));
        System.out.println(Ordering.natural().sortedCopy(names));
        System.out.println(Ordering.natural().reverse().max(names) + " " + Ordering.natural().min(names));

        ImmutableMap<String, Integer> ages = ImmutableMap.of("ann", 31, "bob", 27);
        System.out.println(ages + " " + ages.get("bob") + " " + ages.containsKey("cy"));
        Map<String, Integer> built = ImmutableMap.<String, Integer>builder().put("x", 1).put("y", 2).build();
        System.out.println(built.keySet() + " " + built.values());

        ImmutableSet<Integer> set = ImmutableSet.of(3, 1, 3, 2);
        System.out.println(set + " " + Sets.intersection(set, ImmutableSet.of(2, 3, 9)));
        System.out.println(Sets.union(ImmutableSet.of("a"), ImmutableSet.of("b", "a")));
        System.out.println(Sets.difference(ImmutableSet.of(1, 2, 3), ImmutableSet.of(2)));

        List<Integer> nums = Lists.newArrayList(1, 2, 3, 4, 5, 6);
        System.out.println(Lists.partition(nums, 4));
        System.out.println(Lists.reverse(nums) + " " + Iterables.getLast(nums) + " " + Iterables.size(nums));
        System.out.println(Iterables.frequency(ImmutableList.of("a", "b", "a"), "a"));

        Multimap<String, String> byCity = ArrayListMultimap.create();
        byCity.put("se", "anna");
        byCity.put("se", "lee");
        byCity.put("pdx", "kim");
        System.out.println(byCity.get("se") + " " + byCity.size() + " " + byCity.containsEntry("pdx", "kim"));

        Multiset<String> words = HashMultiset.create();
        words.add("a");
        words.add("b");
        words.add("a");
        System.out.println(words.count("a") + " " + words.count("z") + " " + words.elementSet().size());

        BiMap<String, Integer> codes = HashBiMap.create();
        codes.put("one", 1);
        codes.put("two", 2);
        System.out.println(codes.inverse().get(2) + " " + codes.get("one"));

        Table<String, String, Integer> grid = HashBasedTable.create();
        grid.put("row1", "colA", 10);
        grid.put("row1", "colB", 20);
        grid.put("row2", "colA", 30);
        System.out.println(grid.row("row1").size() + " " + grid.column("colA").size() + " " + grid.get("row2", "colA"));

        Map<String, Integer> filtered = Maps.filterValues(ages, v -> v > 30);
        System.out.println(filtered);
        System.out.println(Maps.uniqueIndex(ImmutableList.of("ab", "cd"), s -> s.substring(0, 1)).keySet());

        System.out.println(ImmutableList.copyOf(new String[] {"z", "y"}).reverse());

        Range<Integer> r = Range.closedOpen(1, 5);
        System.out.println(r + " " + r.contains(5) + " " + r.contains(1) + " " + Range.atLeast(10).contains(42));
    }
}
