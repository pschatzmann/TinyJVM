package java.lang;

import java.io.IOException;
import java.nio.CharBuffer;

/**
 * A source of characters that a Reader or other object can read into a CharBuffer.
 */
public interface Readable {
    int read(CharBuffer cb) throws IOException;
}
