package java.sql;

// A permission for the database operations (java.sql.SQLPermission). Permissions are not checked.
public final class SQLPermission extends java.security.BasicPermission {
    public SQLPermission(String name) {
        super(name);
    }
}
