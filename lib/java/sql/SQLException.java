package java.sql;

import java.util.Iterator;

// A database access error (java.sql.SQLException), with its SQL state, error code and chain of next errors.
public class SQLException extends Exception implements Iterable<Throwable> {
    private final String sqlState;
    private final int vendorCode;
    private SQLException next;

    public SQLException() {
        this(null, null, 0, null);
    }

    public SQLException(String reason) {
        this(reason, null, 0, null);
    }

    public SQLException(String reason, String SQLState) {
        this(reason, SQLState, 0, null);
    }

    public SQLException(String reason, String SQLState, int vendorCode) {
        this(reason, SQLState, vendorCode, null);
    }

    public SQLException(String reason, String SQLState, Throwable cause) {
        this(reason, SQLState, 0, cause);
    }

    public SQLException(String reason, String SQLState, int vendorCode, Throwable cause) {
        super(reason, cause);
        this.sqlState = SQLState;
        this.vendorCode = vendorCode;
    }

    public SQLException(Throwable cause) {
        this(cause == null ? null : cause.toString(), null, 0, cause);
    }

    public String getSQLState() {
        return sqlState;
    }

    public int getErrorCode() {
        return vendorCode;
    }

    public SQLException getNextException() {
        return next;
    }

    public void setNextException(SQLException ex) {
        SQLException last = this;
        while (last.next != null) last = last.next;
        last.next = ex;
    }

    public Iterator<Throwable> iterator() {
        java.util.List<Throwable> all = new java.util.ArrayList<Throwable>();
        for (SQLException e = this; e != null; e = e.next) all.add(e);
        return all.iterator();
    }
}
