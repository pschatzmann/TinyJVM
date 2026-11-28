package java.nio.file.attribute;

import java.util.Set;

// The POSIX attributes of a file (java.nio.file.attribute.PosixFileAttributes).
public interface PosixFileAttributes extends BasicFileAttributes {
    UserPrincipal owner();

    GroupPrincipal group();

    Set<PosixFilePermission> permissions();
}
