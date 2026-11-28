import com.google.gson.Gson;

// gson: POJO serialization and deserialization through reflection.
public class GsonTest {
    static class Point {
        int x;
        int y;
        String label;

        Point() {
        }

        Point(int x, int y, String label) {
            this.x = x;
            this.y = y;
            this.label = label;
        }
    }

    public static void main(String[] args) {
        Gson gson = new Gson();
        System.out.println(gson.toJson(new Point(1, 2, "p")));
        Point p = gson.fromJson("{\"x\":5,\"y\":6,\"label\":\"q\"}", Point.class);
        System.out.println(p.x + " " + p.y + " " + p.label);
    }
}
