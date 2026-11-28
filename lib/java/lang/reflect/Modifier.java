package java.lang.reflect;

/**
 * Decodes the access and other modifiers of classes and members, such as public, static and final.
 */
public class Modifier {
    public static final int PUBLIC = 0x00000001;
    public static final int PRIVATE = 0x00000002;
    public static final int PROTECTED = 0x00000004;
    public static final int STATIC = 0x00000008;
    public static final int FINAL = 0x00000010;
    public static final int SYNCHRONIZED = 0x00000020;
    public static final int VOLATILE = 0x00000040;
    public static final int TRANSIENT = 0x00000080;
    public static final int NATIVE = 0x00000100;
    public static final int INTERFACE = 0x00000200;
    public static final int ABSTRACT = 0x00000400;
    public static final int STRICT = 0x00000800;

    private Modifier() {}

    public static boolean isStatic(int mod) { return (mod & STATIC) != 0; }

    public static boolean isPublic(int mod) { return (mod & PUBLIC) != 0; }

    public static boolean isFinal(int mod) { return (mod & FINAL) != 0; }

    public static boolean isPrivate(int mod) { return (mod & PRIVATE) != 0; }

    public static boolean isProtected(int mod) { return (mod & PROTECTED) != 0; }

    public static boolean isSynchronized(int mod) { return (mod & SYNCHRONIZED) != 0; }

    public static boolean isVolatile(int mod) { return (mod & VOLATILE) != 0; }

    public static boolean isTransient(int mod) { return (mod & TRANSIENT) != 0; }

    public static boolean isNative(int mod) { return (mod & NATIVE) != 0; }

    public static boolean isInterface(int mod) { return (mod & INTERFACE) != 0; }

    public static boolean isAbstract(int mod) { return (mod & ABSTRACT) != 0; }

    public static boolean isStrict(int mod) { return (mod & STRICT) != 0; }

    // The modifiers in the order of the JDK's Modifier.toString.
    public static String toString(int mod) {
        StringBuilder sb = new StringBuilder();
        if (isPublic(mod)) sb.append("public ");
        if (isProtected(mod)) sb.append("protected ");
        if (isPrivate(mod)) sb.append("private ");
        if (isAbstract(mod)) sb.append("abstract ");
        if (isStatic(mod)) sb.append("static ");
        if (isFinal(mod)) sb.append("final ");
        if (isTransient(mod)) sb.append("transient ");
        if (isVolatile(mod)) sb.append("volatile ");
        if (isSynchronized(mod)) sb.append("synchronized ");
        if (isNative(mod)) sb.append("native ");
        if (isStrict(mod)) sb.append("strictfp ");
        if (isInterface(mod)) sb.append("interface ");
        int n = sb.length();
        return n > 0 && sb.charAt(n - 1) == ' ' ? sb.substring(0, n - 1) : sb.toString();
    }
}
