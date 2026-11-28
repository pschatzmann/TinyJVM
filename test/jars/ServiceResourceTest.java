import java.io.BufferedReader;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.net.URL;
import java.util.Enumeration;
import java.util.ServiceLoader;

import org.apache.logging.log4j.util.PropertySource;

// Resources of the class path (ClassLoader.getResources, URL.openStream) and service providers
// (META-INF/services through ServiceLoader), using the services that log4j-api ships.
public class ServiceResourceTest {
    public static void main(String[] args) throws Exception {
        ClassLoader loader = ClassLoader.getSystemClassLoader();
        String services = "META-INF/services/org.apache.logging.log4j.util.PropertySource";

        Enumeration<URL> urls = loader.getResources(services);
        int count = 0;
        while (urls.hasMoreElements()) {
            URL url = urls.nextElement();
            count++;
            BufferedReader reader = new BufferedReader(new InputStreamReader(url.openStream(), "UTF-8"));
            try {
                String line;
                while ((line = reader.readLine()) != null) {
                    System.out.println("entry: " + line);
                }
            } finally {
                reader.close();
            }
        }
        System.out.println("resources: " + count);

        InputStream in = loader.getResourceAsStream("/" + services);
        System.out.println("absolute name found: " + (in != null));
        if (in != null) {
            in.close();
        }
        System.out.println("missing: " + loader.getResource("no/such/resource.txt"));
        System.out.println("missing stream: " + loader.getResourceAsStream("no/such/resource.txt"));

        int providers = 0;
        for (PropertySource source : ServiceLoader.load(PropertySource.class)) {
            providers++;
            System.out.println("provider: " + source.getClass().getName() + " priority " + source.getPriority());
        }
        System.out.println("providers: " + providers);
    }
}
