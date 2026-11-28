package java.nio.file.attribute;

// The DOS attributes of a file (java.nio.file.attribute.DosFileAttributes). A file is read-only when none of its
// write bits is set; the other flags are not kept, and are false.
public interface DosFileAttributes extends BasicFileAttributes {
    boolean isReadOnly();

    boolean isHidden();

    boolean isArchive();

    boolean isSystem();
}
