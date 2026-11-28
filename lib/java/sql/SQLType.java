package java.sql;

// The SQLType interface of java.sql: its declarations as in the JDK (the implementations are the
// drivers' classes).
public interface SQLType {
    java.lang.String getName();
    java.lang.String getVendor();
    java.lang.Integer getVendorTypeNumber();
}
