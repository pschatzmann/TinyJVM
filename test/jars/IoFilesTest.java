import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.File;
import java.io.InputStream;
import java.io.StringReader;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import org.apache.commons.io.ByteOrderMark;
import org.apache.commons.io.FileUtils;
import org.apache.commons.io.FilenameUtils;
import org.apache.commons.io.IOUtils;
import org.apache.commons.io.input.BOMInputStream;
import org.apache.commons.io.input.CharSequenceInputStream;
import org.apache.commons.io.input.ReaderInputStream;
import org.apache.commons.io.output.WriterOutputStream;
import java.io.StringWriter;
import org.apache.commons.io.input.CharSequenceInputStream;
import org.apache.commons.io.input.CountingInputStream;
import org.apache.commons.io.input.ReaderInputStream;
import org.apache.commons.io.output.NullOutputStream;
import org.apache.commons.io.output.TeeOutputStream;

// commons-io beyond the basics: the stream wrappers (byte order marks, counting, tee, the reader and writer
// adapters) and FileUtils in a directory of the working directory (written, read, copied, listed). The directory
// is removed with FileUtils.deleteDirectory (it reads and changes the permissions of the files).
public class IoFilesTest {
    public static void main(String[] args) throws Exception {
        byte[] withBom = {(byte) 0xEF, (byte) 0xBB, (byte) 0xBF, 'h', 'i'};
        BOMInputStream bom = new BOMInputStream(new ByteArrayInputStream(withBom), ByteOrderMark.UTF_8);
        System.out.println(bom.hasBOM() + " " + bom.getBOM() + " " + IOUtils.toString(bom, StandardCharsets.UTF_8));
        BOMInputStream plain = new BOMInputStream(new ByteArrayInputStream(new byte[] {'o', 'k'}), ByteOrderMark.UTF_8);
        System.out.println(plain.hasBOM() + " " + IOUtils.toString(plain, StandardCharsets.UTF_8));
        InputStream fromChars = new CharSequenceInputStream("chars as bytes", StandardCharsets.UTF_8);
        System.out.println(IOUtils.toString(fromChars, StandardCharsets.UTF_8));
        InputStream fromReader = new ReaderInputStream(new StringReader("reader to stream"), StandardCharsets.UTF_8);
        System.out.println(IOUtils.toString(fromReader, StandardCharsets.UTF_8));
        StringWriter sw = new StringWriter();
        WriterOutputStream wos = new WriterOutputStream(sw, StandardCharsets.UTF_8);
        wos.write("writer out".getBytes(StandardCharsets.UTF_8));
        wos.flush();
        System.out.println(sw.toString());
        System.out.println(ByteOrderMark.UTF_16LE.getCharsetName() + " " + ByteOrderMark.UTF_16LE.length());

        CountingInputStream counting = new CountingInputStream(new ByteArrayInputStream("counted bytes".getBytes(StandardCharsets.UTF_8)));
        byte[] first = new byte[7];
        IOUtils.readFully(counting, first);
        System.out.println(new String(first, StandardCharsets.UTF_8) + " " + counting.getByteCount());
        System.out.println(IOUtils.skip(counting, 3) + " " + IOUtils.toString(counting, StandardCharsets.UTF_8) + " " + counting.getByteCount());

        ByteArrayOutputStream a = new ByteArrayOutputStream();
        ByteArrayOutputStream b = new ByteArrayOutputStream();
        TeeOutputStream tee = new TeeOutputStream(a, b);
        tee.write("tee".getBytes(StandardCharsets.UTF_8));
        tee.close();
        System.out.println(a.toString("UTF-8") + " " + b.toString("UTF-8") + " " + NullOutputStream.NULL_OUTPUT_STREAM.getClass().getSimpleName());


        File dir = new File("iofiles-test-dir");
        FileUtils.deleteDirectory(dir);
        File nested = new File(dir, "sub");
        FileUtils.forceMkdir(nested);
        File text = new File(nested, "note.txt");
        FileUtils.writeStringToFile(text, "first line\nsecond line\n", StandardCharsets.UTF_8);
        System.out.println(FileUtils.readFileToString(text, StandardCharsets.UTF_8).length() + " " + text.length());
        System.out.println(FileUtils.readLines(text, StandardCharsets.UTF_8));
        File copy = new File(dir, "copy.txt");
        FileUtils.copyFile(text, copy);
        System.out.println(FileUtils.contentEquals(text, copy) + " " + FileUtils.sizeOf(dir) + " " + FileUtils.sizeOfDirectory(nested));
        FileUtils.writeByteArrayToFile(new File(dir, "data.bin"), new byte[] {1, 2, 3});
        System.out.println(FileUtils.readFileToByteArray(new File(dir, "data.bin")).length);

        List<String> names = new ArrayList<String>();
        for (File f : FileUtils.listFiles(dir, null, true)) {
            names.add(FilenameUtils.separatorsToUnix(dir.toPath().relativize(f.toPath()).toString()));
        }
        Collections.sort(names);
        System.out.println(names);
        System.out.println(FileUtils.getFile(dir, "sub", "note.txt").exists() + " " + FileUtils.byteCountToDisplaySize(2048));

        FileUtils.deleteDirectory(dir);
        System.out.println("removed " + dir.exists());
    }
}
