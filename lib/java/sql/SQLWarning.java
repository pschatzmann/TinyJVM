package java.sql;

// A database access warning (java.sql.SQLWarning).
public class SQLWarning extends SQLException {
    public SQLWarning() {
    }

    public SQLWarning(String reason) {
        super(reason);
    }

    public SQLWarning getNextWarning() {
        return (SQLWarning) getNextException();
    }

    public void setNextWarning(SQLWarning w) {
        setNextException(w);
    }
}
