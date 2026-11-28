package java.security;

/**
 * Base class of the permissions that guard operations.
 */
public abstract class Permission {
    private final String name;

    public Permission(String name) {
        this.name = name;
    }

    public String getName() {
        return name;
    }
}
