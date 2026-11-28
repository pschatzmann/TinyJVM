package java.lang;

// One frame of a stack trace (java.lang.StackTraceElement). The VM keeps no frames, so traces are empty and
// this class is only the type of their elements.
/**
 * One frame of a stack trace: the class, method, file and line where an exception was created.
 */
public final class StackTraceElement implements java.io.Serializable {
    private final String declaringClass;
    private final String methodName;
    private final String fileName;
    private final int lineNumber;

    public StackTraceElement(String declaringClass, String methodName, String fileName, int lineNumber) {
        this.declaringClass = declaringClass;
        this.methodName = methodName;
        this.fileName = fileName;
        this.lineNumber = lineNumber;
    }

    public String getFileName() {
        return fileName;
    }

    public int getLineNumber() {
        return lineNumber;
    }

    public String getClassName() {
        return declaringClass;
    }

    public String getMethodName() {
        return methodName;
    }

    // The elements of a trace: each frame is "class<TAB>method<TAB>file<TAB>line" (see Builtins.h).
    static StackTraceElement[] fromTrace(Object[] frames) {
        if (frames == null) {
            return new StackTraceElement[0];
        }
        StackTraceElement[] out = new StackTraceElement[frames.length];
        for (int i = 0; i < frames.length; i++) {
            String[] parts = ((String) frames[i]).split("\t", -1);
            int line = Integer.parseInt(parts[3]);
            out[i] = new StackTraceElement(parts[0], parts[1], parts[2].length() == 0 ? null : parts[2], line);
        }
        return out;
    }

    public String toString() {
        return declaringClass + "." + methodName + "(" + (fileName == null ? "Unknown Source" : fileName) + ")";
    }
}
