import java.text.ChoiceFormat;
import java.text.DecimalFormat;
import java.text.MessageFormat;
import java.text.NumberFormat;
import java.text.ParseException;
import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.TimeZone;
import java.time.LocalDate;
import java.time.LocalDateTime;

// java.text (numbers, choices, messages, dates) and the %e and %t conversions of String.format.
public class TextFormatTest {
    public static void main(String[] args) throws Exception {
        DecimalFormat money = new DecimalFormat("#,##0.00");
        System.out.println(money.format(1234567.891));
        System.out.println(money.format(-0.5));
        System.out.println(new DecimalFormat("0.###").format(3.14159));
        System.out.println(new DecimalFormat("0.###").format(2.0));
        System.out.println(new DecimalFormat("000").format(7));
        System.out.println(new DecimalFormat("#.#").format(0.25));
        System.out.println(new DecimalFormat("#.#").format(0.35));
        System.out.println(new DecimalFormat("#%").format(0.256));
        System.out.println(new DecimalFormat("0.00E0").format(12345));
        System.out.println(new DecimalFormat("#,##0.###").format(1000L));

        NumberFormat nf = NumberFormat.getInstance();
        System.out.println(nf.format(1234.5));
        System.out.println(NumberFormat.getPercentInstance().format(0.5));
        System.out.println(NumberFormat.getCurrencyInstance().format(1234.5));
        System.out.println(NumberFormat.getIntegerInstance().format(2.5));
        System.out.println(nf.parse("1,234.5"));
        System.out.println(money.parse("1,000.25"));

        System.out.println(MessageFormat.format("{0} has {1} items", "Ann", 3));
        System.out.println(MessageFormat.format("total {0,number,#.##}", 3.14159));
        System.out.println(MessageFormat.format("{0,choice,0#none|1#one|1<many}", 1));
        System.out.println(MessageFormat.format("It''s {0}", "ok"));

        ChoiceFormat choice = new ChoiceFormat("0#zero|1#one|2<more");
        System.out.println(choice.format(0) + choice.format(1) + choice.format(5));

        SimpleDateFormat sdf = new SimpleDateFormat("yyyy-MM-dd HH:mm:ss");
        sdf.setTimeZone(TimeZone.getTimeZone("UTC"));
        Date d = new Date(1000000000000L);
        System.out.println(sdf.format(d));
        System.out.println(sdf.parse("2020-02-29 12:30:00").getTime());
        SimpleDateFormat f2 = new SimpleDateFormat("dd MMM yyyy h:mm a");
        f2.setTimeZone(TimeZone.getTimeZone("UTC"));
        System.out.println(f2.format(d));
        System.out.println(f2.parse("05 Mar 1999 3:04 PM").getTime());
        try {
            sdf.parse("bogus");
        } catch (ParseException e) {
            System.out.println("parse error at " + e.getErrorOffset());
        }

        System.out.println(String.format("%e", 12345.678));
        System.out.println(String.format("%.2e", 0.000123));
        System.out.println(String.format("%E", 1.0));
        System.out.println(String.format("%12.3e|", -2.5));

        LocalDateTime t = LocalDateTime.of(2001, 9, 9, 1, 46, 40, 500000000);
        System.out.println(String.format("%tF %tT", t, t));
        System.out.println(String.format("%tB %tb %tA %ta", t, t, t, t));
        System.out.println(String.format("%tH:%tM:%tS.%tL %tp", t, t, t, t, t));
        System.out.println(String.format("%tr %tD", t, t));
        System.out.println(String.format("%tj %te %tI %tk", t, t, t, t));
        System.out.println(String.format("%TB", t));
        LocalDate ld = LocalDate.of(1999, 12, 31);
        System.out.println(String.format("%tY/%tm/%td", ld, ld, ld));
    }
}
