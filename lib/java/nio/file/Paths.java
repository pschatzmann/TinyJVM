package java.nio.file;

import java.net.URI;

// Creates paths (java.nio.file.Paths).
public final class Paths {
    private Paths() {
    }

    public static Path get(String first, String... more) {
        return FileSystems.getDefault().getPath(first, more);
    }

    // A file: URI gives its path; the other URIs are not supported.
    public static Path get(URI uri) {
        String text = uri.toString();
        if (!text.startsWith("file:")) throw new IllegalArgumentException("URI is not a file: " + uri);
        String rest = text.substring("file:".length());
        if (rest.startsWith("//")) rest = rest.substring(2);
        return new FsPath(rest);
    }
}
