package java.util;

// A point in time read and written by field (year, month, day, ...), in the
// default time zone. Only the Gregorian calendar is provided (GregorianCalendar).
/**
 * Base class for calendars, with fields for the date and time and arithmetic on them.
 */
public abstract class Calendar {
    public static final int ERA = 0;
    public static final int YEAR = 1;
    public static final int MONTH = 2;
    public static final int WEEK_OF_YEAR = 3;
    public static final int DATE = 5;
    public static final int DAY_OF_MONTH = 5;
    public static final int DAY_OF_YEAR = 6;
    public static final int DAY_OF_WEEK = 7;
    public static final int AM_PM = 9;
    public static final int HOUR = 10;
    public static final int HOUR_OF_DAY = 11;
    public static final int MINUTE = 12;
    public static final int SECOND = 13;
    public static final int MILLISECOND = 14;

    public static final int JANUARY = 0;
    public static final int FEBRUARY = 1;
    public static final int MARCH = 2;
    public static final int APRIL = 3;
    public static final int MAY = 4;
    public static final int JUNE = 5;
    public static final int JULY = 6;
    public static final int AUGUST = 7;
    public static final int SEPTEMBER = 8;
    public static final int OCTOBER = 9;
    public static final int NOVEMBER = 10;
    public static final int DECEMBER = 11;
    public static final int SUNDAY = 1;
    public static final int MONDAY = 2;
    public static final int TUESDAY = 3;
    public static final int WEDNESDAY = 4;
    public static final int THURSDAY = 5;
    public static final int FRIDAY = 6;
    public static final int SATURDAY = 7;
    public static final int AM = 0;
    public static final int PM = 1;

    protected long time;
    private TimeZone zone = TimeZone.getDefault();

    protected Calendar() {
        this.time = System.currentTimeMillis();
    }

    public static Calendar getInstance() {
        return new GregorianCalendar();
    }

    public static Calendar getInstance(TimeZone zone) {
        Calendar c = new GregorianCalendar();
        c.setTimeZone(zone);
        return c;
    }

    public static Calendar getInstance(Locale locale) {
        return new GregorianCalendar();
    }

    public static Calendar getInstance(TimeZone zone, Locale locale) {
        return getInstance(zone);
    }

    // A copy with the same time and time zone.
    public Object clone() {
        Calendar c = new GregorianCalendar();
        c.setTimeZone(zone);
        c.setTimeInMillis(time);
        return c;
    }

    public long getTimeInMillis() {
        return time;
    }

    public void setTimeInMillis(long millis) {
        time = millis;
    }

    public Date getTime() {
        return new Date(time);
    }

    public void setTime(Date date) {
        time = date.getTime();
    }

    public TimeZone getTimeZone() {
        return zone;
    }

    public void setTimeZone(TimeZone value) {
        zone = value;
    }

    // The fields of the time in this calendar's zone: {year, month (1-12), day, hour, minute, second, millisecond,
    // day of week (SUNDAY = 1), day of year}.
    protected int[] fields() {
        return CivilTime.fields(time, zone.getOffset(time));
    }

    public int get(int field) {
        int[] f = fields();
        switch (field) {
            case ERA: return 1;
            case YEAR: return f[0];
            case MONTH: return f[1] - 1;
            case DAY_OF_MONTH: return f[2];
            case DAY_OF_YEAR: return f[8];
            case DAY_OF_WEEK: return f[7];
            case AM_PM: return f[3] < 12 ? AM : PM;
            case HOUR: return f[3] % 12;
            case HOUR_OF_DAY: return f[3];
            case MINUTE: return f[4];
            case SECOND: return f[5];
            case MILLISECOND: return f[6];
            default: throw new IllegalArgumentException("unsupported field " + field);
        }
    }

    // Stores the time of the given fields (the month counts from 0; the fields may be out of range).
    private void store(int year, int month0, int day, int hour, int minute, int second, int millis) {
        time = CivilTime.toMillis(year + CivilTime.floorDiv(month0, 12), CivilTime.floorMod(month0, 12) + 1, day,
                hour, minute, second, millis, zone.getOffset(time));
    }

    public void set(int field, int value) {
        int[] f = fields();
        int year = f[0], month0 = f[1] - 1, day = f[2], hour = f[3], minute = f[4], second = f[5], millis = f[6];
        switch (field) {
            case YEAR: year = value; day = Math.min(day, CivilTime.lengthOfMonth(year, month0 + 1)); break;
            case MONTH: {
                year = year + CivilTime.floorDiv(value, 12);
                day = Math.min(day, CivilTime.lengthOfMonth(year, CivilTime.floorMod(value, 12) + 1));
                month0 = value;
                break;
            }
            case DAY_OF_MONTH: day = value; break;
            case HOUR_OF_DAY: hour = value; break;
            case MINUTE: minute = value; break;
            case SECOND: second = value; break;
            case MILLISECOND: millis = value; break;
            default: throw new IllegalArgumentException("unsupported field " + field);
        }
        store(year, month0, day, hour, minute, second, millis);
    }

    public final void set(int year, int month, int date, int hourOfDay, int minute, int second) {
        set(YEAR, year);
        set(MONTH, month);
        set(DAY_OF_MONTH, date);
        set(HOUR_OF_DAY, hourOfDay);
        set(MINUTE, minute);
        set(SECOND, second);
    }

    // The fields are always computed leniently here.
    public void setLenient(boolean lenient) {
    }

    public final void set(int year, int month, int date) {
        set(YEAR, year);
        set(MONTH, month);
        set(DAY_OF_MONTH, date);
    }

    public void add(int field, int amount) {
        int[] f = fields();
        int year = f[0], month0 = f[1] - 1, day = f[2];
        switch (field) {
            case YEAR: {
                int y = year + amount;
                store(y, month0, Math.min(day, CivilTime.lengthOfMonth(y, month0 + 1)), f[3], f[4], f[5], f[6]);
                return;
            }
            case MONTH: {
                int total = month0 + amount;
                int y = year + CivilTime.floorDiv(total, 12);
                int m0 = CivilTime.floorMod(total, 12);
                store(y, m0, Math.min(day, CivilTime.lengthOfMonth(y, m0 + 1)), f[3], f[4], f[5], f[6]);
                return;
            }
            // A fixed offset has no daylight saving time, so these are plain amounts of milliseconds.
            case DAY_OF_MONTH: time += amount * CivilTime.MILLIS_PER_DAY; break;
            case HOUR_OF_DAY: time += amount * 3600000L; break;
            case MINUTE: time += amount * 60000L; break;
            case SECOND: time += amount * 1000L; break;
            case MILLISECOND: time += amount; break;
            default: throw new IllegalArgumentException("unsupported field " + field);
        }
    }

    private int firstDayOfWeek = SUNDAY;
    private int minimalDaysInFirstWeek = 1;

    public int getFirstDayOfWeek() {
        return firstDayOfWeek;
    }

    public void setFirstDayOfWeek(int value) {
        firstDayOfWeek = value;
    }

    public int getMinimalDaysInFirstWeek() {
        return minimalDaysInFirstWeek;
    }

    public void setMinimalDaysInFirstWeek(int value) {
        minimalDaysInFirstWeek = value;
    }

    // The Gregorian change date is fixed (proleptic Gregorian calendar).
    public void setGregorianChange(Date date) {
    }

    public int getMinimum(int field) {
        switch (field) {
            case MONTH: case HOUR_OF_DAY: case MINUTE: case SECOND: case MILLISECOND: case AM_PM: case ERA:
                return 0;
            default: return 1;
        }
    }

    public int getMaximum(int field) {
        switch (field) {
            case YEAR: return 292278994;
            case MONTH: return 11;
            case DAY_OF_MONTH: return 31;
            case DAY_OF_YEAR: return 366;
            case DAY_OF_WEEK: return 7;
            case HOUR: return 11;
            case HOUR_OF_DAY: return 23;
            case MINUTE: case SECOND: return 59;
            case MILLISECOND: return 999;
            case AM_PM: return 1;
            default: return 1;
        }
    }

    public int getGreatestMinimum(int field) {
        return getMinimum(field);
    }

    public int getLeastMaximum(int field) {
        return getMaximum(field);
    }

    public int getActualMinimum(int field) {
        return getMinimum(field);
    }

    // The maximum for the current date, for example 28 or 29 days in February.
    public int getActualMaximum(int field) {
        switch (field) {
            case DAY_OF_MONTH: {
                int[] f = fields();
                return CivilTime.lengthOfMonth(f[0], f[1]);
            }
            case DAY_OF_YEAR: {
                int year = fields()[0];
                return CivilTime.lengthOfMonth(year, 2) == 29 ? 366 : 365;
            }
            default: return getMaximum(field);
        }
    }

    public void clear() {
        time = 0;
    }
}
