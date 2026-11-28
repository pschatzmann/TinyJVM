package java.security;

public abstract class Permission {
    private final String name;

    public Permission(String name) {
        this.name = name;
    }

    public String getName() {
        return name;
    }
}
