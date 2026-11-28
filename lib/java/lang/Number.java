package java.lang;

/**
 * Abstract superclass of the numeric wrapper classes (Byte, Short, Integer, Long, Float, Double).
 */
public abstract class Number {
    public Number() {}

    public abstract int intValue();

    public abstract long longValue();

    public abstract float floatValue();

    public abstract double doubleValue();

    public byte byteValue() { return (byte) intValue(); }

    public short shortValue() { return (short) intValue(); }
}
