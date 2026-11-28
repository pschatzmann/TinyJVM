package org.apache.harmony.math.internal.nls;

// Replacement for the Harmony message catalog: messages are the keys themselves.
public class Messages {
    static public String getString(String msg) { return msg; }
    static public String getString(String msg, Object arg) { return msg + ": " + arg; }
    static public String getString(String msg, int arg) { return msg + ": " + arg; }
    static public String getString(String msg, char arg) { return msg + ": " + arg; }
}
