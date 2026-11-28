package java.sql;

// The client properties were not set (java.sql.SQLClientInfoException).
public class SQLClientInfoException extends SQLException {
    public SQLClientInfoException() {
    }

    public SQLClientInfoException(String reason) {
        super(reason);
    }
}
