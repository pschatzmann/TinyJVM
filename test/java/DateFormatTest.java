import java.text.SimpleDateFormat;
import java.util.Calendar;
import java.util.Date;
import java.util.Locale;
import java.util.TimeZone;

// Dates at fixed offsets: formatting, parsing (and the refused dates), calendar fields and arithmetic. The zones are
// fixed ("GMT", "GMT+02:00"), so the output does not depend on the reference JDK's default time zone.
public class DateFormatTest {
    public static void main(String[] args) throws Exception {
        SimpleDateFormat f = new SimpleDateFormat("yyyy-MM-dd HH:mm:ss.SSS EEEE MMMM a hh z yy", Locale.US);
        f.setTimeZone(TimeZone.getTimeZone("GMT"));
        long[] times = {0L, 951782400000L, -2208988800000L, 1700000000123L, 4102444800000L, -86400000L * 800L};
        for (long t : times) {
            System.out.println(f.format(new Date(t)));
        }

        SimpleDateFormat plus = new SimpleDateFormat("yyyy-MM-dd HH:mm:ss zzz", Locale.US);
        plus.setTimeZone(TimeZone.getTimeZone("GMT+02:00"));
        System.out.println(plus.format(new Date(1700000000123L)));

        SimpleDateFormat parse = new SimpleDateFormat("yyyy-MM-dd HH:mm:ss", Locale.US);
        parse.setTimeZone(TimeZone.getTimeZone("GMT"));
        System.out.println(parse.parse("2000-02-29 12:34:56").getTime());
        System.out.println(parse.parse("1970-01-01 00:00:00").getTime());
        System.out.println(parse.parse("2001-02-29 00:00:00").getTime());
        System.out.println(parse.parse("2001-13-01 00:00:00").getTime());
        System.out.println(parse.parse("2001-01-01 25:00:00").getTime());

        Calendar c = Calendar.getInstance(TimeZone.getTimeZone("GMT+02:00"));
        c.setTimeInMillis(1700000000123L);
        System.out.println(c.get(Calendar.YEAR) + " " + c.get(Calendar.MONTH) + " " + c.get(Calendar.DAY_OF_MONTH)
                + " " + c.get(Calendar.HOUR_OF_DAY) + " " + c.get(Calendar.MINUTE) + " " + c.get(Calendar.SECOND)
                + " " + c.get(Calendar.MILLISECOND) + " " + c.get(Calendar.DAY_OF_WEEK) + " " + c.get(Calendar.DAY_OF_YEAR));
        c.set(Calendar.MONTH, Calendar.FEBRUARY);
        System.out.println(c.getTimeInMillis() + " " + c.getActualMaximum(Calendar.DAY_OF_MONTH));
        c.add(Calendar.MONTH, 13);
        System.out.println(c.getTimeInMillis() + " " + c.get(Calendar.MONTH));
        c.add(Calendar.DAY_OF_MONTH, 40);
        System.out.println(c.getTimeInMillis());
        c.set(2024, Calendar.MARCH, 1, 6, 30, 15);
        System.out.println(c.getTimeInMillis() + " " + c.getActualMaximum(Calendar.DAY_OF_YEAR));
    }
}
