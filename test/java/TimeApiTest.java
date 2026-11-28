import java.time.DayOfWeek;
import java.time.Duration;
import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.time.Month;
import java.time.Period;
import java.time.YearMonth;
import java.time.ZoneId;
import java.time.ZoneOffset;
import java.time.ZonedDateTime;
import java.time.format.DateTimeFormatter;
import java.time.temporal.ChronoUnit;

public class TimeApiTest {
    public static void main(String[] args) {
        LocalDate d = LocalDate.of(2024, 2, 28);
        System.out.println(d.plusDays(2) + " " + d.getDayOfWeek() + " " + d.isLeapYear() + " " + d.lengthOfMonth());
        System.out.println(d.withDayOfMonth(1) + " " + d.getDayOfYear() + " " + d.minusMonths(3));
        System.out.println(LocalDate.parse("2020-06-15").getMonth() + " " + Month.of(3) + " " + Month.MARCH.plus(11));
        System.out.println(DayOfWeek.MONDAY.plus(9) + " " + YearMonth.of(2023, 2).lengthOfMonth());
        System.out.println(ChronoUnit.DAYS.between(LocalDate.of(2024, 1, 1), LocalDate.of(2024, 12, 31)));
        System.out.println(Period.between(LocalDate.of(2000, 1, 15), LocalDate.of(2024, 3, 10)));

        LocalTime t = LocalTime.of(13, 45, 10);
        System.out.println(t.plusMinutes(30) + " " + t.getHour() + " " + t.withNano(5000000));
        LocalDateTime dt = LocalDateTime.of(2024, 12, 31, 23, 59, 30);
        System.out.println(dt + " " + dt.plusSeconds(45) + " " + dt.toLocalDate().getYear());

        System.out.println(Duration.ofSeconds(3725) + " " + Duration.ofMillis(1500).getSeconds()
                + " " + Duration.between(LocalTime.of(9, 0), LocalTime.of(17, 30)).toMinutes());
        System.out.println(Duration.ofHours(25).plusMinutes(5).toString());

        Instant i = Instant.ofEpochSecond(1700000000L);
        System.out.println(i + " " + i.plusMillis(250) + " " + i.getEpochSecond());
        System.out.println(ZoneOffset.ofHours(2) + " " + ZoneOffset.ofHoursMinutes(-5, -30));

        ZonedDateTime utc = ZonedDateTime.of(dt, ZoneId.of("UTC"));
        System.out.println(utc + " " + utc.toInstant());
        ZonedDateTime paris = ZonedDateTime.of(LocalDateTime.of(2024, 7, 1, 12, 0), ZoneId.of("Europe/Paris"));
        System.out.println(paris + " " + paris.withZoneSameInstant(ZoneId.of("UTC")));
        System.out.println(ZonedDateTime.of(LocalDateTime.of(2024, 1, 15, 9, 0), ZoneId.of("Europe/Paris")).getOffset());

        System.out.println(DateTimeFormatter.ISO_LOCAL_DATE.format(d) + " " + d.format(DateTimeFormatter.ISO_DATE));
        System.out.println(DateTimeFormatter.ofPattern("yyyy/MM/dd HH:mm").format(dt));
        System.out.println(LocalDateTime.parse("2021-03-04T05:06:07").getSecond());
    }
}
