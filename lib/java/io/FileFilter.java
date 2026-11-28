package java.io;

// A filter of files (java.io.FileFilter).
/**
 * Decides which files are accepted by File.listFiles.
 */
public interface FileFilter {
    boolean accept(File pathname);
}
