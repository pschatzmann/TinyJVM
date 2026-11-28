package java.net;

import java.security.BasicPermission;

// Permissions are not enforced by TinyJVM; the class exists for API compatibility.
/**
 * A named permission for network operations.
 */
public final class NetPermission extends BasicPermission {
    public NetPermission(String name) {
        super(name);
    }

    public NetPermission(String name, String actions) {
        super(name, actions);
    }
}
