import java.io.IOException;
import java.io.StringWriter;
import org.apache.commons.csv.CSVFormat;
import org.apache.commons.csv.CSVPrinter;

// The printer loads commons-io's stream adapters, which use java.util.stream.BaseStream.
public class CsvPrinterTest {
    public static void main(String[] args) throws IOException {
        StringWriter sw = new StringWriter();
        CSVPrinter printer = new CSVPrinter(sw, CSVFormat.DEFAULT);
        printer.printRecord("id", "comment", "flag");
        printer.printRecord(1, "plain", true);
        printer.printRecord(2, "has, comma", false);
        printer.printRecord(3, "has \"quotes\"", null);
        printer.close();
        System.out.print(sw.toString());

    }
}
