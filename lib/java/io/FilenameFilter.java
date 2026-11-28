package java.io;

// A filter of file names in a directory (java.io.FilenameFilter).
public interface FilenameFilter {
    boolean accept(File dir, String name);
}
