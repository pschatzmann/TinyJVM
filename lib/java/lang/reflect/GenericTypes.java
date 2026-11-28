package java.lang.reflect;

import java.util.ArrayList;
import java.util.List;

// The generic types of classes, read from their Signature attributes (JVMS 4.7.9.1). The VM calls these from
// Class.getGenericInterfaces and Class.getGenericSuperclass (src/tinyjvm/Builtins.h). A class without a
// signature has its raw types. Type variables are named but not linked to their declarations.
/**
 * Reads the generic signatures that a class file records for classes and members.
 */
public final class GenericTypes {
    private GenericTypes() {
    }

    // The Signature attribute of a class, or null (a native: src/tinyjvm/Builtins.h).
    static native String classSignature(Class<?> c);

    public static Type[] interfaces(Class<?> c) {
        String sig = classSignature(c);
        if (sig == null) {
            Class<?>[] raw = c.getInterfaces();
            Type[] types = new Type[raw.length];
            System.arraycopy(raw, 0, types, 0, raw.length);
            return types;
        }
        Parser p = new Parser(sig, c);
        p.skipTypeParameters();
        p.reference();  // the superclass
        List<Type> out = new ArrayList<Type>();
        while (!p.atEnd()) {
            out.add(p.reference());
        }
        return out.toArray(new Type[0]);
    }

    // The Signature attribute of a field, method or constructor, or null (a native: src/tinyjvm/Builtins.h).
    static native String memberSignature(AccessibleObject member);

    public static Type fieldType(Field field) {
        String sig = memberSignature(field);
        if (sig == null) {
            return field.getType();
        }
        return new Parser(sig, field.getDeclaringClass()).reference();
    }

    public static Type returnType(Method method) {
        String sig = memberSignature(method);
        if (sig == null) {
            return method.getReturnType();
        }
        Parser p = new Parser(sig, method.getDeclaringClass());
        p.skipTypeParameters();
        p.expect('(');
        while (p.peek() != ')') {
            p.reference();
        }
        p.expect(')');
        return p.reference();
    }

    // The generic parameter types; the plain ones when there is no signature or it does not match them.
    public static Type[] parameterTypes(Executable member, Class<?>[] raw) {
        String sig = memberSignature(member);
        Type[] plain = new Type[raw.length];
        System.arraycopy(raw, 0, plain, 0, raw.length);
        if (sig == null) {
            return plain;
        }
        Parser p = new Parser(sig, member.getDeclaringClass());
        p.skipTypeParameters();
        p.expect('(');
        List<Type> types = new ArrayList<Type>();
        while (p.peek() != ')') {
            types.add(p.reference());
        }
        return types.size() == raw.length ? types.toArray(new Type[0]) : plain;
    }

    // The declared type variables of a class (from its signature).
    public static TypeVariable<?>[] typeParameters(Class<?> c) {
        return typeVariables(classSignature(c), c);
    }

    // The declared type variables of a method (from its signature).
    public static TypeVariable<?>[] methodTypeParameters(Method method) {
        return typeVariables(memberSignature(method), null);
    }

    private static TypeVariable<?>[] typeVariables(String sig, Class<?> owner) {
        if (sig == null || sig.length() == 0 || sig.charAt(0) != '<') {
            return new TypeVariable<?>[0];
        }
        Parser p = new Parser(sig, owner);
        p.pos = 1;
        List<TypeVariable<?>> out = new ArrayList<TypeVariable<?>>();
        while (p.peek() != '>') {
            int colon = sig.indexOf(':', p.pos);
            out.add(new TypeVariableImpl(sig.substring(p.pos, colon), owner));
            p.pos = colon;
            while (p.peek() == ':') {  // the bounds (the class bound may be empty)
                p.pos++;
                if (p.peek() != ':' && p.peek() != '>') {
                    p.reference();
                }
            }
        }
        return out.toArray(new TypeVariable<?>[0]);
    }

    public static Type superclass(Class<?> c) {
        String sig = classSignature(c);
        if (sig == null) {
            return c.getSuperclass();
        }
        Parser p = new Parser(sig, c);
        p.skipTypeParameters();
        return p.reference();
    }

    private static final class Parser {
        private final String s;
        private final Class<?> owner;
        private int pos;

        Parser(String s, Class<?> owner) {
            this.s = s;
            this.owner = owner;
        }

        boolean atEnd() {
            return pos >= s.length();
        }

        char peek() {
            return s.charAt(pos);
        }

        void expect(char c) {
            if (s.charAt(pos) != c) {
                throw new IllegalArgumentException("signature " + s);
            }
            pos++;
        }

        // <T:...> is skipped: the bounds are not needed for the types the signatures name.
        void skipTypeParameters() {
            if (atEnd() || s.charAt(pos) != '<') {
                return;
            }
            int depth = 0;
            do {
                char c = s.charAt(pos++);
                if (c == '<') {
                    depth++;
                } else if (c == '>') {
                    depth--;
                }
            } while (depth > 0);
        }

        Type reference() {
            char c = s.charAt(pos);
            switch (c) {
                case 'L':
                    return classType();
                case 'T': {
                    int end = s.indexOf(';', pos);
                    String name = s.substring(pos + 1, end);
                    pos = end + 1;
                    return new TypeVariableImpl(name, owner);
                }
                case '[': {
                    pos++;
                    Type component = reference();
                    if (component instanceof Class) {
                        return Array.newInstance((Class<?>) component, 0).getClass();
                    }
                    return new GenericArrayTypeImpl(component);
                }
                default:
                    pos++;
                    return primitive(c);
            }
        }

        private Type classType() {
            pos++;  // 'L'
            StringBuilder name = new StringBuilder();
            List<Type> args = null;
            while (true) {
                char c = s.charAt(pos);
                if (c == ';') {
                    pos++;
                    break;
                }
                if (c == '<') {
                    pos++;
                    args = new ArrayList<Type>();
                    while (s.charAt(pos) != '>') {
                        args.add(typeArgument());
                    }
                    pos++;
                    continue;
                }
                if (c == '.') {  // an inner class of the type before
                    name.append('$');
                    args = null;
                } else {
                    name.append(c == '/' ? '.' : c);
                }
                pos++;
            }
            Class<?> raw = load(name.toString());
            if (args == null) {
                return raw;
            }
            return new ParameterizedTypeImpl(raw, args.toArray(new Type[0]));
        }

        private Type typeArgument() {
            char c = s.charAt(pos);
            if (c == '*') {
                pos++;
                return new WildcardTypeImpl(new Type[] { Object.class }, new Type[0]);
            }
            if (c == '+') {
                pos++;
                return new WildcardTypeImpl(new Type[] { reference() }, new Type[0]);
            }
            if (c == '-') {
                pos++;
                return new WildcardTypeImpl(new Type[] { Object.class }, new Type[] { reference() });
            }
            return reference();
        }

        private static Class<?> load(String dottedName) {
            try {
                return Class.forName(dottedName);
            } catch (ClassNotFoundException e) {
                return Object.class;
            }
        }

        private static Class<?> primitive(char code) {
            switch (code) {
                case 'I': return Integer.TYPE;
                case 'J': return Long.TYPE;
                case 'Z': return Boolean.TYPE;
                case 'B': return Byte.TYPE;
                case 'C': return Character.TYPE;
                case 'S': return Short.TYPE;
                case 'F': return Float.TYPE;
                case 'D': return Double.TYPE;
                default: return Void.TYPE;
            }
        }
    }

    private static final class ParameterizedTypeImpl implements ParameterizedType {
        private final Class<?> raw;
        private final Type[] args;

        ParameterizedTypeImpl(Class<?> raw, Type[] args) {
            this.raw = raw;
            this.args = args;
        }

        public Type[] getActualTypeArguments() {
            return args.clone();
        }

        public Type getRawType() {
            return raw;
        }

        public Type getOwnerType() {
            return null;
        }

        public String toString() {
            StringBuilder sb = new StringBuilder(raw.getName()).append('<');
            for (int i = 0; i < args.length; i++) {
                if (i > 0) {
                    sb.append(", ");
                }
                sb.append(args[i].getTypeName());
            }
            return sb.append('>').toString();
        }
    }

    private static final class TypeVariableImpl implements TypeVariable<GenericDeclaration> {
        private final String name;
        private final Class<?> owner;

        TypeVariableImpl(String name, Class<?> owner) {
            this.name = name;
            this.owner = owner;
        }

        public boolean equals(Object other) {
            return other instanceof TypeVariableImpl && ((TypeVariableImpl) other).name.equals(name)
                    && java.util.Objects.equals(((TypeVariableImpl) other).owner, owner);
        }

        public int hashCode() {
            return name.hashCode() ^ (owner == null ? 0 : owner.hashCode());
        }

        public Type[] getBounds() {
            return new Type[] { Object.class };
        }

        public GenericDeclaration getGenericDeclaration() {
            return owner instanceof GenericDeclaration ? (GenericDeclaration) owner : null;
        }

        public String getName() {
            return name;
        }

        public String toString() {
            return name;
        }
    }

    private static final class WildcardTypeImpl implements WildcardType {
        private final Type[] upper;
        private final Type[] lower;

        WildcardTypeImpl(Type[] upper, Type[] lower) {
            this.upper = upper;
            this.lower = lower;
        }

        public Type[] getUpperBounds() {
            return upper.clone();
        }

        public Type[] getLowerBounds() {
            return lower.clone();
        }

        public String toString() {
            if (lower.length > 0) {
                return "? super " + lower[0].getTypeName();
            }
            return upper[0] == Object.class ? "?" : "? extends " + upper[0].getTypeName();
        }
    }

    private static final class GenericArrayTypeImpl implements GenericArrayType {
        private final Type component;

        GenericArrayTypeImpl(Type component) {
            this.component = component;
        }

        public Type getGenericComponentType() {
            return component;
        }

        public String toString() {
            return component.getTypeName() + "[]";
        }
    }
}
