package java.util;

import java.lang.PropertyNative;

// The properties of System.getProperties(): the standard ones that the VM knows (the same values as
// sysPropertyValue in Builtins.h). Called by the VM; the other properties are not set.
/**
 * Builds the standard system properties and the environment of the VM.
 */
public final class StandardProperties {
    private StandardProperties() {
    }

    public static Properties create() {
        Properties p = new Properties();
        p.put("java.io.tmpdir", System.getProperty("java.io.tmpdir"));  // from the file system of the VM
        p.put("line.separator", "\n");
        p.put("file.separator", "/");
        p.put("path.separator", ":");
        p.put("java.version", "1.8.0");
        p.put("os.name", "TinyJVM");
        String dir = System.getProperty("user.dir");
        if (dir != null) {
            p.put("user.dir", dir);
        }
        // Properties set with System.setProperty (and the ones cleared again).
        for (String name : PropertyNative.userNames()) {
            String value = System.getProperty(name);
            if (value == null) {
                p.remove(name);
            } else {
                p.put(name, value);
            }
        }
        return p;
    }

    // System.getenv(): a device has no environment variables, so the map is empty.
    public static Map<String, String> environment() {
        return new HashMap<String, String>();
    }
}
