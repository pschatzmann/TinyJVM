package java.io;

// A filter of file names in a directory (java.io.FilenameFilter).
/**
 * Decides which file names are accepted by File.list.
 */
public interface FilenameFilter {
    boolean accept(File dir, String name);
}
