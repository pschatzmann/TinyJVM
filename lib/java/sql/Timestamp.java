package java.sql;

// A date and time with nanoseconds (java.sql.Timestamp).
public class Timestamp extends java.util.Date {
    private int nanos;

    public Timestamp(long time) {
        super(time);
    }

    // The fields of a local date and time (year from 1900, month from 0).
    public Timestamp(int year, int month, int date, int hour, int minute, int second, int nano) {
        super(Time.millis(year + 1900, month, date, hour, minute, second, nano / 1000000));
        nanos = nano;
    }

    public int getNanos() {
        return nanos;
    }

    public void setNanos(int n) {
        nanos = n;
    }
}
