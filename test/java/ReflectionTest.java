import java.lang.reflect.Constructor;
import java.lang.reflect.Field;
import java.lang.reflect.InvocationTargetException;
import java.lang.reflect.Method;
import java.lang.reflect.Modifier;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

public class ReflectionTest {
    static int counter = 5;
    public int count;
    private String label = "x";
    protected long big;
    public static final String CONST = "const";

    public ReflectionTest() {
    }

    public ReflectionTest(int start, String label) {
        this.count = start;
        this.label = label;
    }

    public int add(int a, int b) {
        return a + b;
    }

    public static String greet(String who) {
        return "hello " + who;
    }

    private double half(double v) {
        return v / 2;
    }

    public long widen(int v, long w) {
        return v + w;
    }

    public void fail() {
        throw new IllegalStateException("boom");
    }

    public String getLabel() {
        return label;
    }

    public static void main(String[] args) throws Exception {
        List<String> fields = new ArrayList<String>();
        for (Field f : ReflectionTest.class.getDeclaredFields()) {
            fields.add(f.getName() + " " + f.getType().getName() + " " + Modifier.toString(f.getModifiers()));
        }
        Collections.sort(fields);
        for (String s : fields) System.out.println(s);

        List<String> methods = new ArrayList<String>();
        for (Method m : ReflectionTest.class.getDeclaredMethods()) {
            methods.add(m.getName() + " " + m.getReturnType().getName() + " " + m.getParameterTypes().length
                    + " " + Modifier.toString(m.getModifiers()));
        }
        Collections.sort(methods);
        for (String s : methods) System.out.println(s);

        ReflectionTest t = new ReflectionTest(7, "seven");
        System.out.println(t.count + " " + t.getLabel());
        Field count = ReflectionTest.class.getField("count");
        count.set(t, 42);
        System.out.println(count.get(t) + " " + t.count);
        Field label = ReflectionTest.class.getDeclaredField("label");
        label.setAccessible(true);
        System.out.println(label.get(t) + " " + label.getType().getSimpleName());
        label.set(t, "changed");
        System.out.println(t.getLabel());

        Field counter = ReflectionTest.class.getDeclaredField("counter");
        System.out.println(counter.get(null));
        counter.setInt(null, 9);
        System.out.println(counter.get(null));
        System.out.println(ReflectionTest.class.getField("CONST").get(null));

        Method add = ReflectionTest.class.getMethod("add", int.class, int.class);
        System.out.println(add.invoke(t, 2, 3));
        System.out.println(ReflectionTest.class.getMethod("greet", String.class).invoke(null, "world"));
        Method half = ReflectionTest.class.getDeclaredMethod("half", double.class);
        half.setAccessible(true);
        System.out.println(half.invoke(t, 9.0));
        System.out.println(ReflectionTest.class.getMethod("widen", int.class, long.class).invoke(t, 3, 4L));

        Constructor<ReflectionTest> ctor = ReflectionTest.class.getConstructor(int.class, String.class);
        ReflectionTest made = ctor.newInstance(11, "eleven");
        System.out.println(made.count + " " + made.getLabel());
        System.out.println(ReflectionTest.class.getConstructor().newInstance().getLabel());

        try {
            ReflectionTest.class.getMethod("fail").invoke(t);
        } catch (InvocationTargetException e) {
            System.out.println("target " + e.getTargetException().getClass().getName() + " " + e.getCause().getMessage());
        }
        try {
            add.invoke(t, 1);
        } catch (IllegalArgumentException e) {
            System.out.println("arguments rejected");
        }
        try {
            ReflectionTest.class.getMethod("missing", int.class);
        } catch (NoSuchMethodException e) {
            System.out.println("no method");
        }
        try {
            ReflectionTest.class.getDeclaredField("nothing");
        } catch (NoSuchFieldException e) {
            System.out.println("no field");
        }
        System.out.println(add.toString());
        System.out.println(add.getDeclaringClass().getName() + " " + add.getName());
    }
}
