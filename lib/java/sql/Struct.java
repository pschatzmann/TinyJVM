package java.sql;

// The Struct interface of java.sql: its declarations as in the JDK (the implementations are the
// drivers' classes).
public interface Struct {
    java.lang.String getSQLTypeName() throws java.sql.SQLException;
    java.lang.Object[] getAttributes() throws java.sql.SQLException;
    java.lang.Object[] getAttributes(java.util.Map<java.lang.String, java.lang.Class<?>> arg0) throws java.sql.SQLException;
}
