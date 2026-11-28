public class IdleSwapTest {
  static class Rare {
    static int twice(int x) { return x * 2; }
  }

  static class Busy {
    static int spin(int x) { return x + 1; }
  }

  public static void main(String[] args) {
    // Rare runs at the start and again at the end. In between it is idle, so with --code-idle
    // its code is written to a file and read back on the second call.
    System.out.println("first " + Rare.twice(21));
    int n = 0;
    for (int i = 0; i < 20000; i++) n = Busy.spin(n);
    System.out.println("busy " + n);
    System.out.println("second " + Rare.twice(5));
  }
}
