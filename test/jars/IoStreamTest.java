import java.io.ByteArrayInputStream;
import java.io.StringReader;
import org.apache.commons.io.IOUtils;

// The commons-io calls that go through the stream API (readLines, which uses BufferedReader.lines()) and
// through the java.nio.file types (toByteArray, via the builder API).
public class IoStreamTest {
    public static void main(String[] args) throws Exception {
        System.out.println(IOUtils.readLines(new StringReader("x\ny\nz")).size());
        System.out.println(IOUtils.toByteArray(new ByteArrayInputStream(new byte[] {1, 2, 3})).length);
    }
}
