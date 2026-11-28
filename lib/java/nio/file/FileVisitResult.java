package java.nio.file;

// The result of a visit to a file tree step (java.nio.file.FileVisitResult).
public enum FileVisitResult {
    CONTINUE, TERMINATE, SKIP_SUBTREE, SKIP_SIBLINGS
}
