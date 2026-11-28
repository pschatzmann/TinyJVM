package java.lang;

import java.io.ByteArrayInputStream;
import java.io.InputStream;
import java.net.URL;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Enumeration;
import java.util.List;

// Class loading is done by the VM's class sources, so there is no loader of classes that a program can
// define. The resources of the sources (jars and directories on the class path) are found by name: the
// system class loader returns their URLs (protocol "tinyjvm") and their bytes.
/**
 * Loads classes and resources. The VM has one loader that finds classes in the embedded or attached class sources.
 */
public abstract class ClassLoader {
    private static final ClassLoader SYSTEM = new ClassLoader() {
    };

    public static ClassLoader getSystemClassLoader() {
        return SYSTEM;
    }

    public static URL getSystemResource(String name) {
        return SYSTEM.getResource(name);
    }

    public static InputStream getSystemResourceAsStream(String name) {
        return SYSTEM.getResourceAsStream(name);
    }

    public static Enumeration<URL> getSystemResources(String name) {
        return SYSTEM.getResources(name);
    }

    // Names are relative: a name with a leading '/' is not found (as on the JDK).
    public URL getResource(String name) {
        if (!relative(name) || ResourceNative.count(name) == 0) {
            return null;
        }
        return url(name, 0);
    }

    public InputStream getResourceAsStream(String name) {
        if (!relative(name)) {
            return null;
        }
        byte[] bytes = ResourceNative.read(name, 0);
        return bytes == null ? null : new ByteArrayInputStream(bytes);
    }

    public Enumeration<URL> getResources(String name) {
        List<URL> urls = new ArrayList<URL>();
        if (relative(name)) {
            int count = ResourceNative.count(name);
            for (int i = 0; i < count; i++) {
                urls.add(url(name, i));
            }
        }
        return Collections.enumeration(urls);
    }

    public ClassLoader getParent() {
        return null;
    }

    // Loads a class by its binary name, through the VM's class sources.
    public Class<?> loadClass(String name) throws ClassNotFoundException {
        return Class.forName(name);
    }

    private static boolean relative(String name) {
        return name != null && !name.startsWith("/");
    }

    // The resource name of a URL made by url(): the path without its leading '/'.
    static String resourceName(String path) {
        return path.startsWith("/") ? path.substring(1) : path;
    }

    private static URL url(String path, int index) {
        try {
            return new URL(ResourceHandler.PROTOCOL, String.valueOf(index), -1, "/" + path,
                    new ResourceHandler());
        } catch (java.net.MalformedURLException e) {
            throw new IllegalStateException(e.getMessage());
        }
    }
}
