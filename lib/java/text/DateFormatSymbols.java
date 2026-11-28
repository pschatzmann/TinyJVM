package java.text;

import java.util.Locale;

// The names of the eras, months, weekdays and am/pm markers (java.text.DateFormatSymbols). The VM has the
// English names for every locale.
/**
 * The names of the months, days and eras in a locale, used for date formatting.
 */
public class DateFormatSymbols implements Cloneable {
    private static final String[] ERAS = { "BC", "AD" };
    private static final String[] MONTHS = { "January", "February", "March", "April", "May", "June", "July",
            "August", "September", "October", "November", "December", "" };
    private static final String[] SHORT_MONTHS = { "Jan", "Feb", "Mar", "Apr", "May", "Jun", "Jul", "Aug", "Sep",
            "Oct", "Nov", "Dec", "" };
    private static final String[] WEEKDAYS = { "", "Sunday", "Monday", "Tuesday", "Wednesday", "Thursday",
            "Friday", "Saturday" };
    private static final String[] SHORT_WEEKDAYS = { "", "Sun", "Mon", "Tue", "Wed", "Thu", "Fri", "Sat" };
    private static final String[] AM_PM = { "AM", "PM" };

    private String[] eras = ERAS.clone();
    private String[] months = MONTHS.clone();
    private String[] shortMonths = SHORT_MONTHS.clone();
    private String[] weekdays = WEEKDAYS.clone();
    private String[] shortWeekdays = SHORT_WEEKDAYS.clone();
    private String[] ampm = AM_PM.clone();

    public DateFormatSymbols() {
    }

    public DateFormatSymbols(Locale locale) {
    }

    public static DateFormatSymbols getInstance() {
        return new DateFormatSymbols();
    }

    public static DateFormatSymbols getInstance(Locale locale) {
        return new DateFormatSymbols(locale);
    }

    public String[] getEras() {
        return eras.clone();
    }

    public void setEras(String[] newEras) {
        eras = newEras.clone();
    }

    public String[] getMonths() {
        return months.clone();
    }

    public void setMonths(String[] newMonths) {
        months = newMonths.clone();
    }

    public String[] getShortMonths() {
        return shortMonths.clone();
    }

    public void setShortMonths(String[] newShortMonths) {
        shortMonths = newShortMonths.clone();
    }

    public String[] getWeekdays() {
        return weekdays.clone();
    }

    public void setWeekdays(String[] newWeekdays) {
        weekdays = newWeekdays.clone();
    }

    public String[] getShortWeekdays() {
        return shortWeekdays.clone();
    }

    public void setShortWeekdays(String[] newShortWeekdays) {
        shortWeekdays = newShortWeekdays.clone();
    }

    public String[] getAmPmStrings() {
        return ampm.clone();
    }

    public void setAmPmStrings(String[] newAmpm) {
        ampm = newAmpm.clone();
    }

    public Object clone() {
        DateFormatSymbols other = new DateFormatSymbols();
        other.eras = eras.clone();
        other.months = months.clone();
        other.shortMonths = shortMonths.clone();
        other.weekdays = weekdays.clone();
        other.shortWeekdays = shortWeekdays.clone();
        other.ampm = ampm.clone();
        return other;
    }
}
