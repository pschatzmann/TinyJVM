// Allocates far more memory over time than the heap holds at once.
// The garbage collector keeps it running; the live set is small.
public class Alloc {
    static int[] keep;
    static int rounds = 0;

    public static void setup() {
        System.out.println("object heap backend ready");
    }

    public static void loop() {
        for (int i = 0; i < 200; i++) {
            int[] tmp = new int[1024];   // 4 KB of garbage per iteration
            tmp[i] = i;
        }
        keep = new int[256];
        rounds++;
        System.out.println("round " + rounds + " ok");
    }
}
