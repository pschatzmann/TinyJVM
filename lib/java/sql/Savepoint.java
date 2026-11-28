package java.sql;

// The Savepoint interface of java.sql: its declarations as in the JDK (the implementations are the
// drivers' classes).
public interface Savepoint {
    int getSavepointId() throws java.sql.SQLException;
    java.lang.String getSavepointName() throws java.sql.SQLException;
}
