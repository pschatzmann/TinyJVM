package java.lang;

public class AssertionError extends Error {
    public AssertionError() { super(); }
    public AssertionError(Object detailMessage) { super(String.valueOf(detailMessage)); }
    public AssertionError(String message, Throwable cause) { super(message, cause); }
}
