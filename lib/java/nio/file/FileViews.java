package java.nio.file;

import java.io.File;
import java.io.IOException;
import java.nio.file.attribute.BasicFileAttributeView;
import java.nio.file.attribute.BasicFileAttributes;
import java.nio.file.attribute.DosFileAttributeView;
import java.nio.file.attribute.DosFileAttributes;
import java.nio.file.attribute.FileTime;
import java.nio.file.attribute.PosixFileAttributeView;
import java.nio.file.attribute.PosixFileAttributes;
import java.nio.file.attribute.PosixFilePermission;
import java.util.EnumSet;
import java.util.Set;

// The attribute views of a file: the basic one (times and kind), the DOS one (the read-only flag) and the POSIX
// one (the permissions), on the java.io file operations and the mode of the file (PosixNative).
final class FileViews {
    private FileViews() {
    }

    static BasicFileAttributeView basic(final Path path) {
        return new BasicFileAttributeView() {
            public String name() {
                return "basic";
            }

            public BasicFileAttributes readAttributes() throws IOException {
                return attributes(path);
            }

            public void setTimes(FileTime lastModifiedTime, FileTime lastAccessTime, FileTime createTime)
                    throws IOException {
                if (lastModifiedTime == null) return;
                setTime(path, lastModifiedTime);
            }
        };
    }

    static DosFileAttributeView dos(final Path path) {
        return new DosFileAttributeView() {
            public String name() {
                return "dos";
            }

            public DosFileAttributes readAttributes() throws IOException {
                return attributes(path);
            }

            public void setReadOnly(boolean value) throws IOException {
                int mode = mode(path);
                int writeBits = 0222;
                setMode(path, value ? mode & ~writeBits : mode | 0200);
            }

            public void setHidden(boolean value) {
            }

            public void setArchive(boolean value) {
            }

            public void setSystem(boolean value) {
            }

            public void setTimes(FileTime lastModifiedTime, FileTime lastAccessTime, FileTime createTime)
                    throws IOException {
                if (lastModifiedTime != null) setTime(path, lastModifiedTime);
            }
        };
    }

    static PosixFileAttributeView posix(final Path path) {
        return new PosixFileAttributeView() {
            public String name() {
                return "posix";
            }

            public PosixFileAttributes readAttributes() throws IOException {
                return attributes(path);
            }

            public void setPermissions(Set<PosixFilePermission> perms) throws IOException {
                setMode(path, bitsOf(perms));
            }

            public void setTimes(FileTime lastModifiedTime, FileTime lastAccessTime, FileTime createTime)
                    throws IOException {
                if (lastModifiedTime != null) setTime(path, lastModifiedTime);
            }
        };
    }

    // The attributes of a file, as the DOS and the POSIX views report them.
    static Attributes attributes(final Path path) throws IOException {
        final File file = path.toFile();
        if (!file.exists()) throw new NoSuchFileException(path.toString());
        return new Attributes(file, mode(path));
    }

    static final class Attributes implements PosixFileAttributes, DosFileAttributes {
        private final File file;
        private final int mode;

        Attributes(File file, int mode) {
            this.file = file;
            this.mode = mode;
        }

        public FileTime lastModifiedTime() {
            return FileTime.fromMillis(file.lastModified());
        }

        public FileTime lastAccessTime() {
            return FileTime.fromMillis(file.lastModified());
        }

        public FileTime creationTime() {
            return FileTime.fromMillis(file.lastModified());
        }

        public boolean isRegularFile() {
            return !file.isDirectory();
        }

        public boolean isDirectory() {
            return file.isDirectory();
        }

        public boolean isSymbolicLink() {
            return false;
        }

        public boolean isOther() {
            return false;
        }

        public long size() {
            return file.length();
        }

        public Object fileKey() {
            return null;
        }

        public java.nio.file.attribute.UserPrincipal owner() {
            return null;
        }

        public java.nio.file.attribute.GroupPrincipal group() {
            return null;
        }

        public Set<PosixFilePermission> permissions() {
            return permissionsOf(mode);
        }

        public boolean isReadOnly() {
            return mode >= 0 && (mode & 0222) == 0;
        }

        public boolean isHidden() {
            return file.getName().startsWith(".");
        }

        public boolean isArchive() {
            return false;
        }

        public boolean isSystem() {
            return false;
        }
    }

    static int mode(Path path) throws IOException {
        if (!path.toFile().exists()) throw new NoSuchFileException(path.toString());
        return PosixNative.mode(path.toString());
    }

    static void setMode(Path path, int mode) throws IOException {
        if (!PosixNative.setMode(path.toString(), mode)) {
            throw new IOException("cannot change the permissions of " + path);
        }
    }

    static void setTime(Path path, FileTime time) throws IOException {
        if (!path.toFile().setLastModified(time.toMillis())) {
            throw new IOException("cannot set the time of " + path);
        }
    }

    static Set<PosixFilePermission> permissionsOf(int mode) {
        Set<PosixFilePermission> out = EnumSet.noneOf(PosixFilePermission.class);
        if (mode < 0) return out;
        PosixFilePermission[] all = {
            PosixFilePermission.OWNER_READ, PosixFilePermission.OWNER_WRITE, PosixFilePermission.OWNER_EXECUTE,
            PosixFilePermission.GROUP_READ, PosixFilePermission.GROUP_WRITE, PosixFilePermission.GROUP_EXECUTE,
            PosixFilePermission.OTHERS_READ, PosixFilePermission.OTHERS_WRITE, PosixFilePermission.OTHERS_EXECUTE};
        for (int i = 0; i < all.length; i++) {
            if ((mode & (0400 >> i)) != 0) out.add(all[i]);
        }
        return out;
    }

    static int bitsOf(Set<PosixFilePermission> perms) {
        int mode = 0;
        for (PosixFilePermission p : perms) {
            mode |= 0400 >> p.ordinal();
        }
        return mode;
    }
}
