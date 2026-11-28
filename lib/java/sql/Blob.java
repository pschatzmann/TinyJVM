package java.sql;

// A binary large object (java.sql.Blob).
public interface Blob {
    long length() throws SQLException;

    java.io.InputStream getBinaryStream() throws SQLException;
}
