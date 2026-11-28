import java.io.IOException;
import java.nio.ByteBuffer;
import java.nio.channels.SeekableByteChannel;
import java.nio.charset.StandardCharsets;
import java.nio.file.FileAlreadyExistsException;
import java.nio.file.FileVisitResult;
import java.nio.file.Files;
import java.nio.file.NoSuchFileException;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.nio.file.SimpleFileVisitor;
import java.nio.file.StandardCopyOption;
import java.nio.file.StandardOpenOption;
import java.nio.file.attribute.BasicFileAttributes;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.stream.Collectors;

// java.nio.file over the file operations: paths, the files and directories, the walks, the channel.
// Works in a directory of the current directory; prints relative paths only.
public class NioFileTest {
    public static void main(String[] args) throws Exception {
        Path root = Paths.get("niofile-test-dir");
        deleteTree(root);

        Path p = Paths.get("a", "b/", "c.txt");
        System.out.println(p + " " + p.getFileName() + " " + p.getParent() + " " + p.getNameCount() + " " + p.getName(1));
        System.out.println(Paths.get("/x//y/./z/../w").normalize() + " " + Paths.get("/").getParent() + " " + Paths.get("/a").getRoot());
        System.out.println(Paths.get("a/b").resolve("c/d") + " " + Paths.get("a").resolve(Paths.get("/abs")));
        System.out.println(Paths.get("a/b/c").startsWith(Paths.get("a/b")) + " " + Paths.get("a/b/c").endsWith("b/c")
                + " " + Paths.get("a/b/c").relativize(Paths.get("a/x")) + " " + Paths.get("a/b").subpath(0, 2));

        Files.createDirectories(root.resolve("sub/deeper"));
        System.out.println(Files.isDirectory(root.resolve("sub")) + " " + Files.exists(root.resolve("missing")));

        Path file = root.resolve("sub/data.txt");
        Files.write(file, "line one\nline two\n".getBytes(StandardCharsets.UTF_8));
        System.out.println(Files.size(file) + " " + Files.isRegularFile(file) + " " + new String(Files.readAllBytes(file), StandardCharsets.UTF_8).length());
        System.out.println(Files.readAllLines(file, StandardCharsets.UTF_8));

        try (java.io.BufferedWriter w = Files.newBufferedWriter(root.resolve("sub/more.txt"), StandardCharsets.UTF_8)) {
            w.write("written");
            w.newLine();
        }
        Files.write(root.resolve("sub/more.txt"), "+appended\n".getBytes(StandardCharsets.UTF_8), StandardOpenOption.APPEND);
        System.out.println(Files.readAllLines(root.resolve("sub/more.txt"), StandardCharsets.UTF_8));

        Files.copy(file, root.resolve("copy.txt"));
        System.out.println(Files.size(root.resolve("copy.txt")));
        try {
            Files.copy(file, root.resolve("copy.txt"));
        } catch (FileAlreadyExistsException e) {
            System.out.println("exists " + e.getClass().getSimpleName());
        }
        Files.copy(file, root.resolve("copy.txt"), StandardCopyOption.REPLACE_EXISTING);
        Files.move(root.resolve("copy.txt"), root.resolve("moved.txt"));
        System.out.println(Files.exists(root.resolve("copy.txt")) + " " + Files.exists(root.resolve("moved.txt")));

        try {
            Files.readAllBytes(root.resolve("nope.bin"));
        } catch (NoSuchFileException e) {
            System.out.println("no such file");
        }
        System.out.println(Files.deleteIfExists(root.resolve("nope.bin")) + " " + Files.deleteIfExists(root.resolve("moved.txt")));

        List<String> names = new ArrayList<String>();
        try (java.nio.file.DirectoryStream<Path> entries = Files.newDirectoryStream(root)) {
            for (Path e : entries) names.add(e.getFileName().toString());
        }
        Collections.sort(names);
        System.out.println(names);

        List<String> walked = Files.walk(root).map(q -> root.relativize(q).toString()).sorted().collect(Collectors.toList());
        System.out.println(walked);

        final List<String> visited = new ArrayList<String>();
        Files.walkFileTree(root, new SimpleFileVisitor<Path>() {
            public FileVisitResult visitFile(Path f, BasicFileAttributes attrs) {
                visited.add("file " + root.relativize(f) + " " + attrs.size());
                return FileVisitResult.CONTINUE;
            }

            public FileVisitResult preVisitDirectory(Path d, BasicFileAttributes attrs) {
                visited.add("dir " + root.relativize(d));
                return FileVisitResult.CONTINUE;
            }
        });
        Collections.sort(visited);
        System.out.println(visited);

        Path chan = root.resolve("channel.bin");
        try (SeekableByteChannel c = Files.newByteChannel(chan, StandardOpenOption.CREATE, StandardOpenOption.WRITE)) {
            c.write(ByteBuffer.wrap("0123456789".getBytes(StandardCharsets.US_ASCII)));
            System.out.println("size " + c.size() + " pos " + c.position());
        }
        try (SeekableByteChannel c = Files.newByteChannel(chan, StandardOpenOption.READ)) {
            c.position(4);
            ByteBuffer buf = ByteBuffer.allocate(3);
            int n = c.read(buf);
            System.out.println(n + " " + new String(buf.array(), StandardCharsets.US_ASCII) + " " + c.position());
        }

        Files.createFile(root.resolve("created.txt"));
        System.out.println(Files.size(root.resolve("created.txt")) + " " + Files.getLastModifiedTime(root.resolve("created.txt")).toMillis() / 1000000000L * 0);

        deleteTree(root);
        System.out.println("removed " + Files.exists(root));
    }

    static void deleteTree(Path p) throws IOException {
        if (!Files.exists(p)) return;
        if (Files.isDirectory(p)) {
            try (java.nio.file.DirectoryStream<Path> children = Files.newDirectoryStream(p)) {
                for (Path c : children) deleteTree(c);
            }
        }
        Files.delete(p);
    }
}
