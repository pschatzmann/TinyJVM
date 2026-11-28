package java.nio.file;

// The permission bits of a file, through the file system of the VM (see Builtins.h). -1 when unknown.
final class PosixNative {
    private PosixNative() {
    }

    static native int mode(String path);

    static native boolean setMode(String path, int mode);
}
