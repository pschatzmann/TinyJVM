import java.io.IOException;
import java.io.StringReader;
import java.io.StringWriter;
import org.apache.commons.csv.CSVFormat;
import org.apache.commons.csv.CSVParser;
import org.apache.commons.csv.CSVPrinter;
import org.apache.commons.csv.CSVRecord;

public class CsvTest {
    public static void main(String[] args) throws IOException {
        String text = "name,qty,price\nbolt,10,0.25\n\"nut, hex\",250,0.05\n\"quote \"\"here\"\"\",1,9.99\n";
        CSVParser parser = CSVParser.parse(new StringReader(text), CSVFormat.DEFAULT.withFirstRecordAsHeader());
        System.out.println(parser.getHeaderMap().keySet());
        int total = 0;
        for (CSVRecord r : parser) {
            System.out.println(r.get("name") + " | " + r.get(1) + " | " + r.get("price") + " | " + r.size());
            total += Integer.parseInt(r.get("qty"));
        }
        System.out.println("total qty " + total);
        parser.close();

        CSVParser tsv = CSVParser.parse("a\tb\tc\n1\t2\t3", CSVFormat.TDF);
        System.out.println(tsv.getRecords().get(1).get(2));
        tsv.close();

        CSVParser ignored = CSVParser.parse("# note\nk;v\n1;2\n", CSVFormat.newFormat(';').withCommentMarker('#').withFirstRecordAsHeader());
        System.out.println(ignored.getRecords().get(0).get("v"));
        ignored.close();
    }
}
