package java.nio.file;

import java.io.File;
import java.net.URI;

// A path in a file system (java.nio.file.Path). TinyJVM provides the type, not a file system: see Files.
public interface Path extends Comparable<Path>, Iterable<Path> {
    FileSystem getFileSystem();

    boolean isAbsolute();

    Path getRoot();

    Path getFileName();

    Path getParent();

    int getNameCount();

    Path getName(int index);

    Path subpath(int beginIndex, int endIndex);

    boolean startsWith(Path other);

    boolean startsWith(String other);

    boolean endsWith(Path other);

    boolean endsWith(String other);

    Path normalize();

    Path resolve(Path other);

    Path resolve(String other);

    Path relativize(Path other);

    Path resolveSibling(Path other);

    Path resolveSibling(String other);

    URI toUri();

    Path toAbsolutePath();

    Path toRealPath(LinkOption... options) throws java.io.IOException;

    File toFile();

    int compareTo(Path other);
}
