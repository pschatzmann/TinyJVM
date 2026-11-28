package java.util;

// Internal to the library (java.text and java.util use it): calendar fields of an instant at a fixed offset from UTC,
// without java.time. The days are counted from the Unix epoch
// with the proleptic Gregorian calendar (the algorithms of H. Hinnant's "date" library).
/**
 * Internal calendar arithmetic: converts between days since the epoch and the year, month and day.
 */
public final class CivilTime {
    public static final long MILLIS_PER_DAY = 86400000L;

    private CivilTime() {
    }

    // Floor division and modulo (Math.floorDiv and floorMod, which the VM's Math does not provide).
    public static int floorDiv(int x, int y) {
        int q = x / y;
        return (x % y != 0 && ((x < 0) != (y < 0))) ? q - 1 : q;
    }

    public static long floorDiv(long x, long y) {
        long q = x / y;
        return (x % y != 0 && ((x < 0) != (y < 0))) ? q - 1 : q;
    }

    public static int floorMod(int x, int y) {
        return x - floorDiv(x, y) * y;
    }

    public static long floorMod(long x, long y) {
        return x - floorDiv(x, y) * y;
    }

    /** Days from 1970-01-01 to the given date (month 1-12, day 1-31; a day past the month's end counts on). */
    public static long daysFromCivil(long year, int month, int day) {
        long y = month <= 2 ? year - 1 : year;
        long era = (y >= 0 ? y : y - 399) / 400;
        long yoe = y - era * 400;
        long doy = (153L * (month > 2 ? month - 3 : month + 9) + 2) / 5 + day - 1;
        long doe = yoe * 365 + yoe / 4 - yoe / 100 + doy;
        return era * 146097 + doe - 719468;
    }

    /** The year, month (1-12) and day of a day count from the epoch. */
    public static long[] civilFromDays(long days) {
        long z = days + 719468;
        long era = (z >= 0 ? z : z - 146096) / 146097;
        long doe = z - era * 146097;
        long yoe = (doe - doe / 1460 + doe / 36524 - doe / 146096) / 365;
        long y = yoe + era * 400;
        long doy = doe - (365 * yoe + yoe / 4 - yoe / 100);
        long mp = (5 * doy + 2) / 153;
        long d = doy - (153 * mp + 2) / 5 + 1;
        long m = mp < 10 ? mp + 3 : mp - 9;
        return new long[] {m <= 2 ? y + 1 : y, m, d};
    }

    public static int lengthOfMonth(int year, int month) {
        return (int) (daysFromCivil(month == 12 ? year + 1 : year, month == 12 ? 1 : month + 1, 1)
                - daysFromCivil(year, month, 1));
    }

    /**
     * The fields of an instant at an offset: {year, month (1-12), day, hour, minute, second, millisecond,
     * day of week (SUNDAY = 1), day of year (1-based)}.
     */
    public static int[] fields(long millis, int offset) {
        long local = millis + offset;
        long days = floorDiv(local, MILLIS_PER_DAY);
        long msOfDay = floorMod(local, MILLIS_PER_DAY);
        long[] ymd = civilFromDays(days);
        int weekday = (int) floorMod(days + 4, 7L) + 1;  // 1970-01-01 was a Thursday
        int dayOfYear = (int) (days - daysFromCivil(ymd[0], 1, 1)) + 1;
        return new int[] {(int) ymd[0], (int) ymd[1], (int) ymd[2],
                (int) (msOfDay / 3600000), (int) (msOfDay / 60000 % 60), (int) (msOfDay / 1000 % 60),
                (int) (msOfDay % 1000), weekday, dayOfYear};
    }

    /** The instant of the given fields at an offset (the fields may be out of range; they are added up). */
    public static long toMillis(long year, int month, int day, int hour, int minute, int second, int millis, int offset) {
        long days = daysFromCivil(year, month, day);
        return days * MILLIS_PER_DAY + hour * 3600000L + minute * 60000L + second * 1000L + millis - offset;
    }
}
