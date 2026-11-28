package java.lang;

import java.io.InputStream;
import java.net.URL;

// Class.getResource and Class.getResourceAsStream (see src/tinyjvm/Builtins.h): a name without a leading '/' is
// relative to the package of the class; a name with one is absolute. The class path lookup is the system loader's.
/**
 * Looks up resources (files packaged with classes) for Class.getResource and getResourceAsStream.
 */
public final class ClassResources {
    private ClassResources() {
    }

    static String resolve(Class<?> c, String name) {
        if (name.startsWith("/")) {
            return name.substring(1);
        }
        String className = c.getName();
        int dot = className.lastIndexOf('.');
        String pkg = dot < 0 ? "" : className.substring(0, dot).replace('.', '/') + "/";
        return pkg + name;
    }

    public static URL resource(Class<?> c, String name) {
        return ClassLoader.getSystemResource(resolve(c, name));
    }

    public static InputStream stream(Class<?> c, String name) {
        return ClassLoader.getSystemResourceAsStream(resolve(c, name));
    }
}
