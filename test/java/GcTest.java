public class GcTest {
    static class Node {
        Node next;
        int value;
        int[] payload;

        Node(Node next, int value) {
            this.next = next;
            this.value = value;
            this.payload = new int[16];
        }
    }

    static Node keep;

    public static void main(String[] args) {
        Node head = null;
        long checksum = 0;
        for (int round = 0; round < 200; round++) {
            // Garbage: short-lived nodes and arrays.
            for (int i = 0; i < 50; i++) {
                Node tmp = new Node(null, i);
                tmp.payload[3] = i;
                checksum += tmp.payload[3];
            }
            // Survivors reachable from a static root.
            head = new Node(head, round);
            if (round % 10 == 0) {
                keep = head;
            }
        }
        int count = 0;
        long sum = 0;
        for (Node n = head; n != null; n = n.next) {
            count++;
            sum += n.value;
        }
        System.out.println("count=" + count);
        System.out.println("sum=" + sum);
        System.out.println("checksum=" + checksum);

        String text = "";
        for (int i = 0; i < 300; i++) {
            text = "s" + i;
        }
        System.out.println(text);
        int kept = 0;
        for (Node n = keep; n != null; n = n.next) kept++;
        System.out.println("kept=" + kept);
    }
}
