package java.nio.file.attribute;

import java.io.IOException;

// A view of the basic attributes of a file (java.nio.file.attribute.BasicFileAttributeView). No view is
// provided by TinyJVM (Files.getFileAttributeView returns null), so the calls are declared, not implemented.
public interface BasicFileAttributeView extends FileAttributeView {
    BasicFileAttributes readAttributes() throws IOException;

    void setTimes(FileTime lastModifiedTime, FileTime lastAccessTime, FileTime createTime) throws IOException;
}
