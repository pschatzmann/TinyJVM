package java.nio.file.spi;

import java.util.ArrayList;
import java.util.List;

// The provider of a file system (java.nio.file.spi.FileSystemProvider). TinyJVM installs none.
public abstract class FileSystemProvider {
    public abstract String getScheme();

    public static List<FileSystemProvider> installedProviders() {
        return new ArrayList<FileSystemProvider>();
    }
}
