package java.nio.file;

import java.io.BufferedReader;
import java.io.BufferedWriter;
import java.io.ByteArrayOutputStream;
import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.io.OutputStream;
import java.io.OutputStreamWriter;
import java.io.RandomAccessFile;
import java.nio.channels.SeekableByteChannel;
import java.nio.charset.Charset;
import java.nio.file.attribute.BasicFileAttributes;
import java.nio.file.attribute.DosFileAttributeView;
import java.nio.file.attribute.PosixFileAttributeView;
import java.nio.file.attribute.BasicFileAttributeView;
import java.nio.file.attribute.FileAttribute;
import java.nio.file.attribute.FileAttributeView;
import java.nio.file.attribute.FileTime;
import java.nio.file.attribute.PosixFilePermission;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Iterator;
import java.util.List;
import java.util.Set;
import java.util.stream.Stream;

// The file operations (java.nio.file.Files), on the file operations of java.io. The paths name files of the
// default file system. The operations that need the host's permissions or attributes (POSIX permissions,
// attribute views, symbolic links, file stores) throw UnsupportedOperationException.
public final class Files {
    private Files() {
    }

    // ---- queries -----------------------------------------------------------------------------------------

    public static boolean exists(Path path, LinkOption... options) {
        return file(path).exists();
    }

    public static boolean notExists(Path path, LinkOption... options) {
        return !file(path).exists();
    }

    public static boolean isDirectory(Path path, LinkOption... options) {
        return file(path).isDirectory();
    }

    public static boolean isRegularFile(Path path, LinkOption... options) {
        File f = file(path);
        return f.exists() && !f.isDirectory();
    }

    public static boolean isSymbolicLink(Path path) {
        return false;
    }

    public static boolean isReadable(Path path) {
        return file(path).canRead();
    }

    public static boolean isWritable(Path path) {
        return file(path).canWrite();
    }

    public static boolean isExecutable(Path path) {
        return false;
    }

    public static boolean isHidden(Path path) throws IOException {
        Path name = path.getFileName();
        return name != null && name.toString().startsWith(".");
    }

    public static long size(Path path) throws IOException {
        File f = existing(path);
        return f.length();
    }

    public static FileTime getLastModifiedTime(Path path, LinkOption... options) throws IOException {
        return FileTime.fromMillis(existing(path).lastModified());
    }

    public static Path setLastModifiedTime(Path path, FileTime time) throws IOException {
        FileViews.setTime(path, time);
        return path;
    }

    public static boolean isSameFile(Path a, Path b) throws IOException {
        return a.toAbsolutePath().normalize().equals(b.toAbsolutePath().normalize());
    }

    // ---- reading and writing -----------------------------------------------------------------------------

    public static InputStream newInputStream(Path path, OpenOption... options) throws IOException {
        return new FileInputStream(existing(path));
    }

    public static OutputStream newOutputStream(Path path, OpenOption... options) throws IOException {
        List<OpenOption> opts = Arrays.asList(options);
        File f = file(path);
        boolean create = opts.isEmpty() || opts.contains(StandardOpenOption.CREATE)
                || opts.contains(StandardOpenOption.CREATE_NEW);
        if (opts.contains(StandardOpenOption.CREATE_NEW) && f.exists()) {
            throw new FileAlreadyExistsException(path.toString());
        }
        if (!f.exists() && !create) throw new NoSuchFileException(path.toString());
        boolean append = opts.contains(StandardOpenOption.APPEND);
        return new FileOutputStream(f, append);
    }

    public static SeekableByteChannel newByteChannel(Path path, OpenOption... options) throws IOException {
        List<OpenOption> opts = Arrays.asList(options);
        boolean append = opts.contains(StandardOpenOption.APPEND);
        boolean write = append || opts.contains(StandardOpenOption.WRITE);
        File f = file(path);
        if (!f.exists()) {
            if (!write || !(opts.isEmpty() || opts.contains(StandardOpenOption.CREATE)
                    || opts.contains(StandardOpenOption.CREATE_NEW))) {
                throw new NoSuchFileException(path.toString());
            }
            new FileOutputStream(f).close();
        } else if (opts.contains(StandardOpenOption.CREATE_NEW)) {
            throw new FileAlreadyExistsException(path.toString());
        }
        if (write && opts.contains(StandardOpenOption.TRUNCATE_EXISTING) && !append) {
            new FileOutputStream(f).close();
        }
        RandomAccessFile raf = new RandomAccessFile(f, write ? "rw" : "r");
        return new SeekableFileChannel(raf, !write || opts.contains(StandardOpenOption.READ), write, append);
    }

    public static BufferedReader newBufferedReader(Path path, Charset cs) throws IOException {
        return new BufferedReader(new InputStreamReader(newInputStream(path), cs));
    }

    public static BufferedWriter newBufferedWriter(Path path, Charset cs, OpenOption... options) throws IOException {
        return new BufferedWriter(new OutputStreamWriter(newOutputStream(path, options), cs));
    }

    public static byte[] readAllBytes(Path path) throws IOException {
        InputStream in = newInputStream(path);
        try {
            return readAll(in);
        } finally {
            in.close();
        }
    }

    public static List<String> readAllLines(Path path, Charset cs) throws IOException {
        BufferedReader reader = newBufferedReader(path, cs);
        try {
            List<String> lines = new ArrayList<String>();
            String line;
            while ((line = reader.readLine()) != null) lines.add(line);
            return lines;
        } finally {
            reader.close();
        }
    }

    public static Path write(Path path, byte[] bytes, OpenOption... options) throws IOException {
        OutputStream out = newOutputStream(path, options);
        try {
            out.write(bytes);
        } finally {
            out.close();
        }
        return path;
    }

    public static long copy(InputStream in, Path target, CopyOption... options) throws IOException {
        if (file(target).exists() && !Arrays.asList(options).contains(StandardCopyOption.REPLACE_EXISTING)) {
            throw new FileAlreadyExistsException(target.toString());
        }
        OutputStream out = new FileOutputStream(file(target));
        try {
            return pump(in, out);
        } finally {
            out.close();
        }
    }

    public static long copy(Path source, OutputStream out) throws IOException {
        InputStream in = newInputStream(source);
        try {
            return pump(in, out);
        } finally {
            in.close();
        }
    }

    public static Path copy(Path source, Path target, CopyOption... options) throws IOException {
        existing(source);
        File dst = file(target);
        if (dst.exists()) {
            if (!Arrays.asList(options).contains(StandardCopyOption.REPLACE_EXISTING)) {
                throw new FileAlreadyExistsException(target.toString());
            }
            dst.delete();
        }
        if (file(source).isDirectory()) {
            if (!dst.mkdir()) throw new IOException("cannot create directory " + target);
        } else {
            copy(newInputStream(source), target, StandardCopyOption.REPLACE_EXISTING);
        }
        return target;
    }

    public static Path move(Path source, Path target, CopyOption... options) throws IOException {
        existing(source);
        File dst = file(target);
        if (dst.exists()) {
            if (!Arrays.asList(options).contains(StandardCopyOption.REPLACE_EXISTING)) {
                throw new FileAlreadyExistsException(target.toString());
            }
            dst.delete();
        }
        if (!file(source).renameTo(dst)) {
            copy(source, target, options);
            delete(source);
        }
        return target;
    }

    // ---- creating and deleting ---------------------------------------------------------------------------

    public static Path createFile(Path path, FileAttribute<?>... attrs) throws IOException {
        File f = file(path);
        if (f.exists()) throw new FileAlreadyExistsException(path.toString());
        if (!f.createNewFile()) throw new NoSuchFileException(path.toString());
        return path;
    }

    public static Path createDirectory(Path dir, FileAttribute<?>... attrs) throws IOException {
        File f = file(dir);
        if (f.exists()) throw new FileAlreadyExistsException(dir.toString());
        if (!f.mkdir()) throw new NoSuchFileException(dir.toString());
        return dir;
    }

    public static Path createDirectories(Path dir, FileAttribute<?>... attrs) throws IOException {
        File f = file(dir);
        if (f.exists() && !f.isDirectory()) throw new FileAlreadyExistsException(dir.toString());
        if (!f.exists() && !f.mkdirs()) throw new IOException("cannot create directories " + dir);
        return dir;
    }

    public static Path createTempFile(Path dir, String prefix, String suffix, FileAttribute<?>... attrs)
            throws IOException {
        File f = File.createTempFile(prefix == null ? "" : prefix, suffix == null ? ".tmp" : suffix,
                dir == null ? null : file(dir));
        return new FsPath(f.getPath());
    }

    public static Path createTempDirectory(String prefix, FileAttribute<?>... attrs) throws IOException {
        return createTempDirectory((Path) null, prefix, attrs);
    }

    public static Path createTempDirectory(Path dir, String prefix, FileAttribute<?>... attrs) throws IOException {
        File f = File.createTempFile(prefix == null ? "" : prefix, "", dir == null ? null : file(dir));
        if (!f.delete() || !f.mkdir()) {
            throw new IOException("cannot create a temporary directory");
        }
        return new FsPath(f.getPath());
    }

    public static void delete(Path path) throws IOException {
        File f = existing(path);
        if (f.isDirectory() && f.list() != null && f.list().length > 0) {
            throw new DirectoryNotEmptyException(path.toString());
        }
        if (!f.delete()) throw new IOException("cannot delete " + path);
    }

    public static boolean deleteIfExists(Path path) throws IOException {
        if (!file(path).exists()) return false;
        delete(path);
        return true;
    }

    // ---- directories and walks ---------------------------------------------------------------------------

    public static DirectoryStream<Path> newDirectoryStream(Path dir) throws IOException {
        return newDirectoryStream(dir, null);
    }

    public static DirectoryStream<Path> newDirectoryStream(Path dir, DirectoryStream.Filter<? super Path> filter)
            throws IOException {
        final List<Path> entries = new ArrayList<Path>();
        for (String name : listNames(dir)) {
            Path p = dir.resolve(name);
            if (filter == null || filter.accept(p)) entries.add(p);
        }
        return new DirectoryStream<Path>() {
            public Iterator<Path> iterator() {
                return entries.iterator();
            }

            public void close() {
            }
        };
    }

    public static Stream<Path> list(Path dir) throws IOException {
        List<Path> out = new ArrayList<Path>();
        for (String name : listNames(dir)) out.add(dir.resolve(name));
        return out.stream();
    }

    public static Stream<Path> walk(Path start, FileVisitOption... options) throws IOException {
        return walk(start, Integer.MAX_VALUE, options);
    }

    public static Stream<Path> walk(Path start, int maxDepth, FileVisitOption... options) throws IOException {
        final List<Path> out = new ArrayList<Path>();
        collect(start, maxDepth, out);
        return out.stream();
    }

    public static Path walkFileTree(Path start, FileVisitor<? super Path> visitor) throws IOException {
        return walkFileTree(start, null, Integer.MAX_VALUE, visitor);
    }

    public static Path walkFileTree(Path start, Set<FileVisitOption> options, int maxDepth,
            FileVisitor<? super Path> visitor) throws IOException {
        visit(start, 0, maxDepth, visitor);
        return start;
    }

    // ---- attributes and permissions (not available through java.io) ------------------------------------

    public static Set<PosixFilePermission> getPosixFilePermissions(Path path, LinkOption... options)
            throws IOException {
        return FileViews.permissionsOf(FileViews.mode(path));
    }

    public static Path setPosixFilePermissions(Path path, Set<PosixFilePermission> perms) throws IOException {
        FileViews.setMode(path, FileViews.bitsOf(perms));
        return path;
    }

    // The basic attributes (size, times, kind) come from java.io; the POSIX and DOS attributes do not.
    @SuppressWarnings("unchecked")
    public static <A extends BasicFileAttributes> A readAttributes(Path path, Class<A> type, LinkOption... options)
            throws IOException {
        if (type.isAssignableFrom(FileViews.Attributes.class)) return (A) FileViews.attributes(path);
        throw unsupported("readAttributes(" + type.getName() + ")");
    }

    // The basic, DOS and POSIX views are supported (on java.io and the mode of the file); the other views give null.
    @SuppressWarnings("unchecked")
    public static <V extends FileAttributeView> V getFileAttributeView(Path path, Class<V> type,
            LinkOption... options) {
        if (type == BasicFileAttributeView.class) return (V) FileViews.basic(path);
        if (type == DosFileAttributeView.class) return (V) FileViews.dos(path);
        if (type == PosixFileAttributeView.class) return (V) FileViews.posix(path);
        return null;
    }


    public static Path readSymbolicLink(Path link) throws IOException {
        throw unsupported("readSymbolicLink");
    }

    public static java.nio.file.FileStore getFileStore(Path path) throws IOException {
        throw unsupported("getFileStore");
    }

    // ---- helpers -----------------------------------------------------------------------------------------

    private static File file(Path path) {
        return path.toFile();
    }

    private static File existing(Path path) throws NoSuchFileException {
        File f = file(path);
        if (!f.exists()) throw new NoSuchFileException(path.toString());
        return f;
    }

    private static List<String> listNames(Path dir) throws IOException {
        File f = existing(dir);
        if (!f.isDirectory()) throw new IOException("not a directory: " + dir);
        List<String> names = new ArrayList<String>();
        String[] listed = f.list();
        if (listed != null) {
            for (String name : listed) names.add(name);
        }
        return names;
    }

    private static void collect(Path start, int depth, List<Path> out) throws IOException {
        out.add(start);
        if (depth <= 0 || !file(start).isDirectory()) return;
        for (String name : listNames(start)) collect(start.resolve(name), depth - 1, out);
    }

    private static FileVisitResult visit(Path path, int depth, int maxDepth, FileVisitor<? super Path> visitor)
            throws IOException {
        BasicFileAttributes attrs = attributes(path);
        if (!attrs.isDirectory() || depth >= maxDepth) {
            return visitor.visitFile(path, attrs);
        }
        FileVisitResult r = visitor.preVisitDirectory(path, attrs);
        if (r == FileVisitResult.TERMINATE) return r;
        if (r == FileVisitResult.SKIP_SUBTREE) return FileVisitResult.CONTINUE;
        for (String name : listNames(path)) {
            FileVisitResult child = visit(path.resolve(name), depth + 1, maxDepth, visitor);
            if (child == FileVisitResult.TERMINATE) return child;
            if (child == FileVisitResult.SKIP_SIBLINGS) break;
        }
        return visitor.postVisitDirectory(path, null);
    }

    private static BasicFileAttributes attributes(final Path path) throws IOException {
        final File f = existing(path);
        return new BasicFileAttributes() {
            public FileTime lastModifiedTime() {
                return FileTime.fromMillis(f.lastModified());
            }

            public FileTime lastAccessTime() {
                return FileTime.fromMillis(f.lastModified());
            }

            public FileTime creationTime() {
                return FileTime.fromMillis(f.lastModified());
            }

            public boolean isRegularFile() {
                return !f.isDirectory();
            }

            public boolean isDirectory() {
                return f.isDirectory();
            }

            public boolean isSymbolicLink() {
                return false;
            }

            public boolean isOther() {
                return false;
            }

            public long size() {
                return f.length();
            }

            public Object fileKey() {
                return null;
            }
        };
    }

    private static byte[] readAll(InputStream in) throws IOException {
        ByteArrayOutputStream out = new ByteArrayOutputStream();
        pump(in, out);
        return out.toByteArray();
    }

    private static long pump(InputStream in, OutputStream out) throws IOException {
        byte[] buf = new byte[4096];
        long total = 0;
        int n;
        while ((n = in.read(buf)) >= 0) {
            out.write(buf, 0, n);
            total += n;
        }
        return total;
    }

    private static UnsupportedOperationException unsupported(String what) {
        return new UnsupportedOperationException("java.nio.file.Files." + what + " is not supported by TinyJVM");
    }
}
