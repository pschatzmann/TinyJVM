package java.io;

// A filter of files (java.io.FileFilter).
public interface FileFilter {
    boolean accept(File pathname);
}
