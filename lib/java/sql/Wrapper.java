package java.sql;

// The Wrapper interface of java.sql: its declarations as in the JDK (the implementations are the
// drivers' classes).
public interface Wrapper {
    <T> T unwrap(java.lang.Class<T> arg0) throws java.sql.SQLException;
    boolean isWrapperFor(java.lang.Class<?> arg0) throws java.sql.SQLException;
}
