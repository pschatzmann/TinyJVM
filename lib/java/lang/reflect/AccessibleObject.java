package java.lang.reflect;

// Base of Field, Method and Constructor. The reflection objects are created by
// the VM; access checks are not enforced, so setAccessible has no effect.
/**
 * Base class of Field, Method and Constructor, with the accessibility flag.
 */
public class AccessibleObject implements AnnotatedElement {
    private boolean accessible;

    protected AccessibleObject() {}

    public void setAccessible(boolean flag) {
        accessible = flag;
    }

    public static void setAccessible(AccessibleObject[] array, boolean flag) {
        for (AccessibleObject member : array) {
            member.setAccessible(flag);
        }
    }

    public boolean isAccessible() {
        return accessible;
    }

    // The class for a JVM type descriptor, such as "I", "[J" or "Ljava/lang/String;".
    static native Class<?> typeOf(String descriptor);

    // The annotations are read from the class file of the member (src/tinyjvm/detail/Annotations.h).
    private native java.lang.annotation.Annotation annotation0(Class<?> annotationClass);

    private native java.lang.annotation.Annotation[] annotations0();

    public <T extends java.lang.annotation.Annotation> T getAnnotation(Class<T> annotationClass) {
        return annotationClass.cast(annotation0(annotationClass));
    }

    public java.lang.annotation.Annotation[] getAnnotations() {
        return annotations0();
    }

    public java.lang.annotation.Annotation[] getDeclaredAnnotations() {
        return annotations0();
    }

    public boolean isAnnotationPresent(Class<? extends java.lang.annotation.Annotation> annotationClass) {
        return getAnnotation(annotationClass) != null;
    }
}
