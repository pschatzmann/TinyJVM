package java.security;

/**
 * A permission with a name and no actions.
 */
public abstract class BasicPermission extends Permission {
    public BasicPermission(String name) {
        super(name);
    }

    public BasicPermission(String name, String actions) {
        super(name);
    }
}
