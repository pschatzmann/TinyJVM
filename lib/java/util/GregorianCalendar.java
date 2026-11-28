package java.util;

/**
 * A calendar with the Gregorian rules for the date, using a fixed time zone offset.
 */
public class GregorianCalendar extends Calendar {
    public static final int BC = 0;
    public static final int AD = 1;

    public GregorianCalendar() {
        super();
    }

    public GregorianCalendar(int year, int month, int dayOfMonth) {
        this(year, month, dayOfMonth, 0, 0, 0);
    }

    public GregorianCalendar(int year, int month, int dayOfMonth, int hourOfDay, int minute, int second) {
        super();
        time = CivilTime.toMillis(year, month + 1, dayOfMonth, hourOfDay, minute, second, 0,
                getTimeZone().getRawOffset());
    }

    public GregorianCalendar(TimeZone zone) {
        super();
        setTimeZone(zone);
    }

    public GregorianCalendar(Locale locale) {
        super();
    }

    public GregorianCalendar(TimeZone zone, Locale locale) {
        this(zone);
    }

    public boolean isLeapYear(int year) {
        return year % 4 == 0 && (year % 100 != 0 || year % 400 == 0);
    }
}
