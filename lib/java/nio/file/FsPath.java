package java.nio.file;

import java.io.File;
import java.net.URI;
import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;

// A path of the default file system (the paths of Paths.get). The path is kept in a normal form: "/" is the
// separator, with no doubled or trailing separators. Only the lexical operations are done here; the file
// operations are in Files, through java.io.
final class FsPath implements Path {
    private final String path;

    FsPath(String raw) {
        this.path = normal(raw);
    }

    static String normal(String raw) {
        StringBuilder sb = new StringBuilder();
        boolean last = false;
        for (int i = 0; i < raw.length(); i++) {
            char c = raw.charAt(i);
            if (c == '/') {
                if (!last && sb.length() > 0 || (sb.length() == 0 && !last && i == 0)) sb.append('/');
                last = true;
            } else {
                sb.append(c);
                last = false;
            }
        }
        int n = sb.length();
        if (n > 1 && sb.charAt(n - 1) == '/') sb.setLength(n - 1);
        return sb.toString();
    }

    private String[] names() {
        List<String> out = new ArrayList<String>();
        for (String part : path.split("/")) {
            if (!part.isEmpty()) out.add(part);
        }
        return out.toArray(new String[out.size()]);
    }

    public FileSystem getFileSystem() {
        return FileSystems.getDefault();
    }

    public boolean isAbsolute() {
        return path.startsWith("/");
    }

    public Path getRoot() {
        return isAbsolute() ? new FsPath("/") : null;
    }

    public Path getFileName() {
        String[] n = names();
        if (n.length == 0) return path.isEmpty() ? this : null;
        return new FsPath(n[n.length - 1]);
    }

    public Path getParent() {
        int idx = path.lastIndexOf('/');
        if (idx < 0) return null;
        if (idx == 0) return path.length() > 1 ? new FsPath("/") : null;
        return new FsPath(path.substring(0, idx));
    }

    public int getNameCount() {
        return names().length;
    }

    public Path getName(int index) {
        String[] n = names();
        if (index < 0 || index >= n.length) throw new IllegalArgumentException("index " + index);
        return new FsPath(n[index]);
    }

    public Path subpath(int beginIndex, int endIndex) {
        String[] n = names();
        if (beginIndex < 0 || endIndex > n.length || beginIndex >= endIndex) {
            throw new IllegalArgumentException("subpath " + beginIndex + ".." + endIndex);
        }
        StringBuilder sb = new StringBuilder();
        for (int i = beginIndex; i < endIndex; i++) {
            if (sb.length() > 0) sb.append('/');
            sb.append(n[i]);
        }
        return new FsPath(sb.toString());
    }

    public boolean startsWith(Path other) {
        FsPath o = (FsPath) other;
        if (o.isAbsolute() != isAbsolute()) return false;
        String[] a = names();
        String[] b = o.names();
        if (b.length > a.length) return false;
        for (int i = 0; i < b.length; i++) {
            if (!a[i].equals(b[i])) return false;
        }
        return true;
    }

    public boolean startsWith(String other) {
        return startsWith(new FsPath(other));
    }

    public boolean endsWith(String other) {
        return endsWith(new FsPath(other));
    }

    public Path resolveSibling(Path other) {
        Path parent = getParent();
        return parent == null ? other : parent.resolve(other);
    }

    public Path resolveSibling(String other) {
        return resolveSibling(new FsPath(other));
    }

    public boolean endsWith(Path other) {
        FsPath o = (FsPath) other;
        if (o.isAbsolute()) return o.path.equals(path);
        String[] a = names();
        String[] b = o.names();
        if (b.length > a.length) return false;
        for (int i = 0; i < b.length; i++) {
            if (!a[a.length - b.length + i].equals(b[i])) return false;
        }
        return true;
    }

    public Path normalize() {
        List<String> out = new ArrayList<String>();
        for (String part : names()) {
            if (part.equals(".")) continue;
            if (part.equals("..") && !out.isEmpty() && !out.get(out.size() - 1).equals("..")) {
                out.remove(out.size() - 1);
            } else if (part.equals("..") && isAbsolute()) {
                continue;  // ".." at the root stays at the root
            } else {
                out.add(part);
            }
        }
        StringBuilder sb = new StringBuilder(isAbsolute() ? "/" : "");
        for (int i = 0; i < out.size(); i++) {
            if (i > 0) sb.append('/');
            sb.append(out.get(i));
        }
        return new FsPath(sb.toString());
    }

    public Path resolve(Path other) {
        FsPath o = (FsPath) other;
        if (o.isAbsolute()) return o;
        if (o.path.isEmpty()) return this;
        if (path.isEmpty()) return o;
        return new FsPath(path + "/" + o.path);
    }

    public Path resolve(String other) {
        return resolve(new FsPath(other));
    }

    public Path relativize(Path other) {
        FsPath o = (FsPath) other;
        String[] a = names();
        String[] b = o.names();
        int common = 0;
        while (common < a.length && common < b.length && a[common].equals(b[common])) common++;
        StringBuilder sb = new StringBuilder();
        for (int i = common; i < a.length; i++) {
            if (sb.length() > 0) sb.append('/');
            sb.append("..");
        }
        for (int i = common; i < b.length; i++) {
            if (sb.length() > 0) sb.append('/');
            sb.append(b[i]);
        }
        return new FsPath(sb.toString());
    }

    public URI toUri() {
        return URI.create("file://" + toAbsolutePath().toString());
    }

    // The VM cannot ask the host for its working directory, and the file operations resolve a relative path
    // against it: a relative path stays as it is.
    public Path toAbsolutePath() {
        return this;
    }

    public Path toRealPath(LinkOption... options) throws java.io.IOException {
        return toAbsolutePath().normalize();
    }

    public File toFile() {
        return new File(path);
    }

    public int compareTo(Path other) {
        return path.compareTo(other.toString());
    }

    public Iterator<Path> iterator() {
        List<Path> out = new ArrayList<Path>();
        for (String part : names()) out.add(new FsPath(part));
        return out.iterator();
    }

    public boolean equals(Object obj) {
        return obj instanceof FsPath && ((FsPath) obj).path.equals(path);
    }

    public int hashCode() {
        return path.hashCode();
    }

    public String toString() {
        return path;
    }
}
