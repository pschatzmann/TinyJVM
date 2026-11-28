package java.util;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.net.URL;

// Loads the providers of a service: the class names listed in META-INF/services/<service name> resources of
// the class path (the same file format as the JDK's). Providers are instantiated with their no-argument
// constructor, in the order the resources and their lines come. Entries that cannot be loaded are skipped.
/**
 * Loads the implementations of a service from the META-INF/services resources of the class path.
 */
public final class ServiceLoader<S> implements Iterable<S> {
    private final Class<S> service;
    private List<S> providers;

    private ServiceLoader(Class<S> service) {
        if (service == null) {
            throw new NullPointerException();
        }
        this.service = service;
    }

    public static <S> ServiceLoader<S> load(Class<S> service) {
        return new ServiceLoader<S>(service);
    }

    public static <S> ServiceLoader<S> load(Class<S> service, ClassLoader loader) {
        return new ServiceLoader<S>(service);
    }

    public Iterator<S> iterator() {
        if (providers == null) {
            providers = loadProviders();
        }
        return providers.iterator();
    }

    // A provider as the stream of stream() gives it: its class, and the instance.
    public interface Provider<S> extends java.util.function.Supplier<S> {
        Class<? extends S> type();

        S get();
    }

    public java.util.stream.Stream<Provider<S>> stream() {
        List<Provider<S>> providers = new ArrayList<Provider<S>>();
        for (final S instance : this) {
            providers.add(new Provider<S>() {
                @SuppressWarnings("unchecked")
                public Class<? extends S> type() {
                    return (Class<? extends S>) instance.getClass();
                }

                public S get() {
                    return instance;
                }
            });
        }
        return providers.stream();
    }

    public void reload() {
        providers = null;
    }

    private List<S> loadProviders() {
        List<S> result = new ArrayList<S>();
        String resource = "META-INF/services/" + service.getName();
        Enumeration<URL> urls = ClassLoader.getSystemResources(resource);
        while (urls.hasMoreElements()) {
            for (String name : names(urls.nextElement())) {
                S provider = instantiate(name);
                if (provider != null) {
                    result.add(provider);
                }
            }
        }
        return result;
    }

    private List<String> names(URL url) {
        List<String> names = new ArrayList<String>();
        try {
            BufferedReader reader = new BufferedReader(new InputStreamReader(url.openStream(), "UTF-8"));
            try {
                String line;
                while ((line = reader.readLine()) != null) {
                    int hash = line.indexOf('#');
                    if (hash >= 0) {
                        line = line.substring(0, hash);
                    }
                    line = line.trim();
                    if (line.length() > 0) {
                        names.add(line);
                    }
                }
            } finally {
                reader.close();
            }
        } catch (IOException e) {
            // An unreadable resource provides nothing.
        }
        return names;
    }

    private S instantiate(String name) {
        try {
            Class<?> c = Class.forName(name);
            if (!service.isAssignableFrom(c)) {
                return null;
            }
            return service.cast(c.newInstance());
        } catch (Throwable e) {
            return null;
        }
    }
}
