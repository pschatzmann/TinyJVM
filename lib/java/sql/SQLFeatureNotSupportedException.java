package java.sql;

// The feature is not supported by the driver (java.sql.SQLFeatureNotSupportedException).
public class SQLFeatureNotSupportedException extends SQLException {
    public SQLFeatureNotSupportedException() {
    }

    public SQLFeatureNotSupportedException(String reason) {
        super(reason);
    }
}
