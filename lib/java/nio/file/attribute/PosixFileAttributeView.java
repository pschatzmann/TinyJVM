package java.nio.file.attribute;

import java.io.IOException;
import java.util.Set;

// A view of the POSIX attributes of a file (java.nio.file.attribute.PosixFileAttributeView). The owner and group
// are not changed.
public interface PosixFileAttributeView extends BasicFileAttributeView {
    String name();

    PosixFileAttributes readAttributes() throws IOException;

    void setPermissions(Set<PosixFilePermission> perms) throws IOException;
}
