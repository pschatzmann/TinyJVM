interface Shape {
    double area();
    default String describe() { return "shape with area " + (int) area(); }
}

abstract class Base implements Shape {
    static int created = 0;
    protected final String name;

    Base(String name) {
        this.name = name;
        created++;
    }

    abstract double scale();

    public String getName() { return name; }
}

class Square extends Base {
    private final int side;

    Square(int side) {
        super("square");
        this.side = side;
    }

    public double area() { return side * side * scale(); }
    double scale() { return 1.0; }
}

class Rect extends Square {
    private final int other;

    Rect(int a, int b) {
        super(a);
        this.other = b;
    }

    @Override public double area() { return super.area() * other; }
}

class Counter {
    static int instances;
    static final int LIMIT = 3;
    static long total = 100L;
    int value;

    Counter() { instances++; }

    static {
        total += 5;
    }
}

public class ObjectsTest {
    public static void main(String[] args) {
        Shape s1 = new Square(4);
        Shape s2 = new Rect(2, 5);
        System.out.println(s1.area());
        System.out.println(s2.area());
        System.out.println(s1.describe());
        System.out.println(s2.describe());
        System.out.println(Base.created);
        System.out.println(((Base) s2).getName());

        System.out.println(s2 instanceof Square);
        System.out.println(s1 instanceof Rect);
        System.out.println(s2 instanceof Shape);

        Counter c1 = new Counter();
        Counter c2 = new Counter();
        c1.value = 10;
        c2.value = c1.value * 2;
        System.out.println(Counter.instances + " " + c2.value);
        System.out.println(Counter.LIMIT + Counter.total);

        Object o = c1;
        System.out.println(o == c1);
        System.out.println(o == c2);
        System.out.println(o.equals(c1) && !o.equals(c2));

        try {
            Object str = "text";
            Square bad = (Square) str;
            System.out.println("no exception " + bad);
        } catch (ClassCastException e) {
            System.out.println("cce");
        }

        Runnable r = new Runnable() {
            public void run() { System.out.println("anonymous run"); }
        };
        r.run();
    }
}
