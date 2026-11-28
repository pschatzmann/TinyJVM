package java.nio.file;

// Matches paths (java.nio.file.PathMatcher).
public interface PathMatcher {
    boolean matches(Path path);
}
