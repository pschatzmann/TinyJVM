package java.security;

// No security manager in TinyJVM: privileged actions simply run.
/**
 * Runs actions with privileges and checks permissions. The VM has no policy, so the checks always pass.
 */
public final class AccessController {
    private AccessController() {}

    public static <T> T doPrivileged(PrivilegedAction<T> action) {
        return action.run();
    }

    // Permissions are not checked (there is no security manager).
    public static void checkPermission(Permission perm) {
    }

    public static <T> T doPrivileged(PrivilegedExceptionAction<T> action) throws PrivilegedActionException {
        try {
            return action.run();
        } catch (RuntimeException e) {
            throw e;
        } catch (Exception e) {
            throw new PrivilegedActionException(e);
        }
    }
}
