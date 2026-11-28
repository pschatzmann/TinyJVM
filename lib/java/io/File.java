package java.io;

import java.util.Random;

// A file or directory path (java.io.File). The path is kept normalized: repeated and
// trailing separators are removed. Operations go through the installed FileSystem.
/**
 * An abstract path name of a file or directory, with operations on the file system.
 */
public class File implements Serializable, Comparable<File> {
    public static final char separatorChar = '/';
    public static final String separator = "/";
    public static final char pathSeparatorChar = ':';
    public static final String pathSeparator = ":";

    private static final Random random = new Random();

    private final String path;

    public File(String pathname) {
        if (pathname == null) throw new NullPointerException();
        this.path = normalize(pathname);
    }

    // The file of a file: URI (the path of the URI).
    public File(java.net.URI uri) {
        this(fileUriPath(uri));
    }

    private static String fileUriPath(java.net.URI uri) {
        if (!uri.isAbsolute()) {
            throw new IllegalArgumentException("URI is not absolute");
        }
        if (!"file".equalsIgnoreCase(uri.getScheme())) {
            throw new IllegalArgumentException("URI scheme is not \"file\"");
        }
        if (uri.getRawAuthority() != null) {
            throw new IllegalArgumentException("URI has an authority component");
        }
        return uri.getPath();
    }

    public File(String parent, String child) {
        if (child == null) throw new NullPointerException();
        if (parent == null) {
            this.path = normalize(child);
        } else if (parent.length() == 0) {
            this.path = normalize("/" + child);
        } else {
            this.path = normalize(parent + "/" + child);
        }
    }

    public File(File parent, String child) {
        this(parent == null ? null : parent.path, child);
    }

    private static String normalize(String p) {
        StringBuilder sb = new StringBuilder(p.length());
        char prev = 0;
        for (int i = 0; i < p.length(); i++) {
            char c = p.charAt(i);
            if (c == '/' && prev == '/') continue;
            sb.append(c);
            prev = c;
        }
        if (sb.length() > 1 && sb.charAt(sb.length() - 1) == '/') sb.setLength(sb.length() - 1);
        return sb.toString();
    }

    public String getName() {
        int index = path.lastIndexOf('/');
        return index < 0 ? path : path.substring(index + 1);
    }

    public String getParent() {
        int index = path.lastIndexOf('/');
        if (index < 0) return null;
        if (index == 0) return path.length() > 1 ? "/" : null;
        return path.substring(0, index);
    }

    public File getParentFile() {
        String parent = getParent();
        return parent == null ? null : new File(parent);
    }

    // The path of this file in java.nio.file (see java.nio.file.Paths).
    public java.nio.file.Path toPath() {
        return java.nio.file.Paths.get(getPath());
    }

    public String getPath() {
        return path;
    }

    public boolean isAbsolute() {
        return path.startsWith("/");
    }

    // The file as a file: URI of its absolute path (a directory ends with '/').
    public java.net.URI toURI() {
        String path = getAbsolutePath();
        if (isDirectory() && !path.endsWith("/")) {
            path = path + "/";
        }
        try {
            return new java.net.URI("file", null, path, null);
        } catch (java.net.URISyntaxException e) {
            throw new Error(e.getMessage());
        }
    }

    // The root of the file system (a device has one).
    public static File[] listRoots() {
        return new File[] { new File("/") };
    }

    public String getAbsolutePath() {
        if (isAbsolute()) return path;
        String cwd = System.getProperty("user.dir");
        return cwd == null ? path : normalize(cwd + "/" + path);
    }

    public File getAbsoluteFile() {
        return new File(getAbsolutePath());
    }

    public String getCanonicalPath() throws IOException {
        return getAbsolutePath();
    }

    public File getCanonicalFile() throws IOException {
        return new File(getCanonicalPath());
    }

    public boolean exists() {
        return FileSystemNative.exists(path);
    }

    public boolean isFile() {
        return exists() && !FileSystemNative.isDirectory(path);
    }

    public boolean isDirectory() {
        return FileSystemNative.isDirectory(path);
    }

    public boolean isHidden() {
        return getName().startsWith(".");
    }

    public boolean canRead() {
        return exists();
    }

    public boolean canWrite() {
        return exists();
    }

    public long length() {
        return FileSystemNative.length(path) < 0 ? 0L : FileSystemNative.length(path);
    }

    // Sets the last modification time, in milliseconds since 1970. False if the file cannot be changed.
    public boolean setLastModified(long time) {
        return FileSystemNative.setLastModified(path, time);
    }

    public long lastModified() {
        return FileSystemNative.lastModified(path);
    }

    public boolean delete() {
        return FileSystemNative.delete(path);
    }

    public boolean mkdir() {
        return FileSystemNative.mkdir(path);
    }

    public boolean mkdirs() {
        if (exists()) return false;
        if (mkdir()) return true;
        File parent = getParentFile();
        return parent != null && parent.mkdirs() && mkdir();
    }

    public boolean renameTo(File dest) {
        if (dest == null) throw new NullPointerException();
        return FileSystemNative.rename(path, dest.path);
    }

    public String[] list() {
        return FileSystemNative.list(path);
    }

    // The names of the entries that the filter accepts.
    public String[] list(FilenameFilter filter) {
        String[] names = list();
        if (names == null || filter == null) return names;
        java.util.ArrayList<String> kept = new java.util.ArrayList<String>();
        for (String name : names) {
            if (filter.accept(this, name)) kept.add(name);
        }
        return kept.toArray(new String[kept.size()]);
    }

    // The entries that the filter accepts.
    public File[] listFiles(FileFilter filter) {
        File[] all = listFiles();
        if (all == null || filter == null) return all;
        java.util.ArrayList<File> kept = new java.util.ArrayList<File>();
        for (File f : all) {
            if (filter.accept(f)) kept.add(f);
        }
        return kept.toArray(new File[kept.size()]);
    }

    public File[] listFiles() {
        String[] names = list();
        if (names == null) return null;
        File[] files = new File[names.length];
        for (int i = 0; i < names.length; i++) files[i] = new File(this, names[i]);
        return files;
    }

    // Creates the file if it does not exist. Returns false when it already exists.
    public boolean createNewFile() throws IOException {
        if (exists()) return false;
        int handle = FileSystemNative.open(path, FileSystemNative.WRITE);
        FileSystemNative.close(handle);
        return true;
    }

    public static File createTempFile(String prefix, String suffix) throws IOException {
        return createTempFile(prefix, suffix, new File(tempDirectory()));
    }

    public static File createTempFile(String prefix, String suffix, File directory) throws IOException {
        if (prefix.length() < 3) throw new IllegalArgumentException("Prefix string too short");
        if (directory == null) directory = new File(tempDirectory());
        String end = suffix == null ? ".tmp" : suffix;
        for (int attempt = 0; attempt < 100; attempt++) {
            File f = new File(directory, prefix + Long.toString(random.nextLong() & 0x7fffffffffffffffL) + end);
            if (f.createNewFile()) return f;
        }
        throw new IOException("cannot create a temporary file");
    }

    private static String tempDirectory() {
        String dir = System.getProperty("java.io.tmpdir");
        return dir == null ? "/tmp" : dir;
    }

    public boolean equals(Object obj) {
        return obj instanceof File && path.equals(((File) obj).path);
    }

    public int hashCode() {
        return path.hashCode() ^ 1234321;
    }

    public int compareTo(File other) {
        return path.compareTo(other.path);
    }

    public String toString() {
        return path;
    }

    // The entries that the filter accepts.
    public File[] listFiles(java.io.FilenameFilter filter) {
        String[] names = list(filter);
        if (names == null) return null;
        File[] out = new File[names.length];
        for (int i = 0; i < names.length; i++) out[i] = new File(this, names[i]);
        return out;
    }
}
