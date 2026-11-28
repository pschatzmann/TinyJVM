package java.lang;

// Native resource lookup (see src/tinyjvm/Builtins.h): the matches of a path over the VM's class sources
// (jars and directories). A match is named by its index among the matches.
final class ResourceNative {
    private ResourceNative() {
    }

    static native int count(String path);

    static native byte[] read(String path, int index);
}
