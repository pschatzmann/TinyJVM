package java.lang.reflect;

// A field of a class. The static or instance slot is read and written by the VM.
/**
 * Information about a field of a class, with get and set access to its value.
 */
public final class Field extends AccessibleObject implements Member {
    private final Class<?> clazz;
    private final String name;
    private final String descriptor;
    private final int modifiers;
    private final int index;

    private Field() {
        clazz = null;
        name = null;
        descriptor = null;
        modifiers = 0;
        index = 0;
    }

    public Class<?> getDeclaringClass() {
        return clazz;
    }

    public String getName() {
        return name;
    }

    public int getModifiers() {
        return modifiers;
    }

    public Class<?> getType() {
        return typeOf(descriptor);
    }

    public boolean isSynthetic() {
        return (modifiers & 0x1000) != 0;
    }

    public boolean isEnumConstant() {
        return (modifiers & 0x4000) != 0;
    }

    public java.lang.reflect.Type getGenericType() {
        return GenericTypes.fieldType(this);
    }

    public Object get(Object obj) throws IllegalAccessException {
        return get0(obj);
    }

    public void set(Object obj, Object value) throws IllegalAccessException {
        set0(obj, value);
    }

    public boolean getBoolean(Object obj) throws IllegalAccessException {
        return ((Boolean) get(obj)).booleanValue();
    }

    public void setBoolean(Object obj, boolean value) throws IllegalAccessException {
        set(obj, Boolean.valueOf(value));
    }

    public byte getByte(Object obj) throws IllegalAccessException {
        return ((Byte) get(obj)).byteValue();
    }

    public void setByte(Object obj, byte value) throws IllegalAccessException {
        set(obj, Byte.valueOf(value));
    }

    public char getChar(Object obj) throws IllegalAccessException {
        return ((Character) get(obj)).charValue();
    }

    public void setChar(Object obj, char value) throws IllegalAccessException {
        set(obj, Character.valueOf(value));
    }

    public short getShort(Object obj) throws IllegalAccessException {
        return ((Short) get(obj)).shortValue();
    }

    public void setShort(Object obj, short value) throws IllegalAccessException {
        set(obj, Short.valueOf(value));
    }

    public int getInt(Object obj) throws IllegalAccessException {
        return ((Integer) get(obj)).intValue();
    }

    public void setInt(Object obj, int value) throws IllegalAccessException {
        set(obj, Integer.valueOf(value));
    }

    public long getLong(Object obj) throws IllegalAccessException {
        return ((Long) get(obj)).longValue();
    }

    public void setLong(Object obj, long value) throws IllegalAccessException {
        set(obj, Long.valueOf(value));
    }

    public float getFloat(Object obj) throws IllegalAccessException {
        return ((Float) get(obj)).floatValue();
    }

    public void setFloat(Object obj, float value) throws IllegalAccessException {
        set(obj, Float.valueOf(value));
    }

    public double getDouble(Object obj) throws IllegalAccessException {
        return ((Double) get(obj)).doubleValue();
    }

    public void setDouble(Object obj, double value) throws IllegalAccessException {
        set(obj, Double.valueOf(value));
    }

    private native Object get0(Object obj);

    private native void set0(Object obj, Object value);

    public String toString() {
        return Modifier.toString(modifiers) + (modifiers == 0 ? "" : " ")
                + getType().getName() + " " + clazz.getName() + "." + name;
    }
}
