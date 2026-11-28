package java.sql;

// The RowId interface of java.sql: its declarations as in the JDK (the implementations are the
// drivers' classes).
public interface RowId {
    boolean equals(java.lang.Object arg0);
    byte[] getBytes();
    java.lang.String toString();
    int hashCode();
}
