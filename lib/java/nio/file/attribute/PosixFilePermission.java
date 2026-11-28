package java.nio.file.attribute;

// The permissions of a POSIX file (java.nio.file.attribute.PosixFilePermission).
public enum PosixFilePermission {
    OWNER_READ, OWNER_WRITE, OWNER_EXECUTE,
    GROUP_READ, GROUP_WRITE, GROUP_EXECUTE,
    OTHERS_READ, OTHERS_WRITE, OTHERS_EXECUTE
}
