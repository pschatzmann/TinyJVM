package java.sql;

import java.util.Calendar;

// A time of day (java.sql.Time): a java.util.Date on 1970-01-01.
public class Time extends java.util.Date {
    public Time(long time) {
        super(time);
    }

    public Time(int hour, int minute, int second) {
        super(millis(1970, 0, 1, hour, minute, second, 0));
    }

    // The milliseconds of a local date and time (the month from 0).
    static long millis(int year, int month, int day, int hour, int minute, int second, int milli) {
        Calendar c = Calendar.getInstance();
        c.set(Calendar.YEAR, year);
        c.set(Calendar.MONTH, month);
        c.set(Calendar.DAY_OF_MONTH, day);
        c.set(Calendar.HOUR_OF_DAY, hour);
        c.set(Calendar.MINUTE, minute);
        c.set(Calendar.SECOND, second);
        c.set(Calendar.MILLISECOND, milli);
        return c.getTimeInMillis();
    }
}
