package java.sql;

import java.util.Calendar;

// A date without time (java.sql.Date): a java.util.Date at midnight.
public class Date extends java.util.Date {
    public Date(long date) {
        super(date);
    }

    // The date of a local year (from 1900), month (0 to 11) and day of the month.
    public Date(int year, int month, int day) {
        super(Time.millis(year + 1900, month, day, 0, 0, 0, 0));
    }

    // "yyyy-mm-dd" (the JDBC escape format).
    public static Date valueOf(String s) {
        String[] parts = s.split("-");
        if (parts.length != 3) {
            throw new IllegalArgumentException("date: " + s);
        }
        return new Date(Integer.parseInt(parts[0]) - 1900, Integer.parseInt(parts[1]) - 1, Integer.parseInt(parts[2]));
    }
}
