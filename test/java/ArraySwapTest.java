import java.util.HashMap;
import java.util.Map;

public class ArraySwapTest {
  public static void main(String[] args) {
    // Large arrays that stay referenced: swapped out under the budget and read back on access.
    byte[][] keep = new byte[8][];
    for (int i = 0; i < keep.length; i++) {
      keep[i] = new byte[8192];
      for (int j = 0; j < keep[i].length; j++) keep[i][j] = (byte) (i * 31 + j);
    }
    // Garbage arrays force collections while the kept ones are out on disk.
    long sum = 0;
    for (int round = 0; round < 40; round++) {
      byte[] tmp = new byte[8192];
      tmp[round] = (byte) round;
      sum += tmp[round];
    }
    // The table of a large HashMap is an array too.
    Map<Integer, String> map = new HashMap<Integer, String>();
    for (int i = 0; i < 2000; i++) map.put(i, "v" + i);
    int bad = 0;
    for (int i = 0; i < keep.length; i++) {
      for (int j = 0; j < keep[i].length; j++) {
        if (keep[i][j] != (byte) (i * 31 + j)) bad++;
      }
    }
    int hits = 0;
    for (int i = 0; i < 2000; i++) {
      if (("v" + i).equals(map.get(i))) hits++;
    }
    System.out.println("sum=" + sum);
    System.out.println("bad=" + bad);
    System.out.println("hits=" + hits);
  }
}
