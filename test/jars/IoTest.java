import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.StringReader;
import java.io.StringWriter;
import java.nio.charset.StandardCharsets;
import org.apache.commons.io.FilenameUtils;
import org.apache.commons.io.IOUtils;
import org.apache.commons.io.input.CharSequenceReader;
import org.apache.commons.io.output.StringBuilderWriter;
import org.apache.commons.io.HexDump;

public class IoTest {
    public static void main(String[] args) throws Exception {
        System.out.println(FilenameUtils.getName("/var/lib/data/report.csv"));
        System.out.println(FilenameUtils.getBaseName("archive.tar.gz") + " " + FilenameUtils.getExtension("archive.tar.gz"));
        System.out.println(FilenameUtils.getPath("a/b/c.txt") + " " + FilenameUtils.getFullPath("/x/y/z.dat"));
        System.out.println(FilenameUtils.normalize("/a/b/../c/./d.txt"));
        System.out.println(FilenameUtils.normalize("/a/../../b") + " " + FilenameUtils.separatorsToUnix("dir\\sub\\f"));
        System.out.println(FilenameUtils.wildcardMatch("report-2026.csv", "report-*.csv") + " " + FilenameUtils.isExtension("x.JSON", "json"));

        byte[] data = "hello, commons-io".getBytes(StandardCharsets.UTF_8);
        ByteArrayOutputStream out = new ByteArrayOutputStream();
        int copied = (int) IOUtils.copyLarge(new ByteArrayInputStream(data), out);
        System.out.println(copied + " " + out.toString("UTF-8"));

        System.out.println(IOUtils.toString(new StringReader("line one")));

        StringWriter sw = new StringWriter();
        IOUtils.write("written", sw);
        System.out.println(sw.toString() + " " + IOUtils.contentEquals(new StringReader("abc"), new StringReader("abc")));

        StringBuilderWriter sbw = new StringBuilderWriter();
        IOUtils.copy(new CharSequenceReader("chars in, chars out"), sbw);
        System.out.println(sbw.toString().length() + " " + sbw);

        System.out.println(IOUtils.lineIterator(new StringReader("a\nb\nc")).next());

        ByteArrayOutputStream dump = new ByteArrayOutputStream();
        HexDump.dump(new byte[] {0x48, 0x69, 0x21, 0x00}, 0, dump, 0);
        System.out.print(dump.toString("UTF-8"));
    }
}
