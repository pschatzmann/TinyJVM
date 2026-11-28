package java.io;

// Reads characters from a file (UTF-8 by default, as the platform charset).
/**
 * A reader for character files, with the platform default character set.
 */
public class FileReader extends InputStreamReader {
    public FileReader(String fileName) throws FileNotFoundException {
        super(new FileInputStream(fileName));
    }

    public FileReader(File file) throws FileNotFoundException {
        super(new FileInputStream(file));
    }
}
