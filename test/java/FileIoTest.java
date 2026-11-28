import java.io.BufferedReader;
import java.io.ByteArrayOutputStream;
import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.FileReader;
import java.io.FileWriter;
import java.io.IOException;
import java.io.InputStream;
import java.io.PrintWriter;
import java.io.RandomAccessFile;
import java.util.Arrays;

// java.io files: File paths and metadata, the stream classes, RandomAccessFile, and the
// file system operations. Works in a directory of the current directory.
public class FileIoTest {
    static void delete(File f) {
        File[] children = f.listFiles();
        if (children != null) {
            for (File c : children) delete(c);
        }
        f.delete();
    }

    public static void main(String[] args) throws Exception {
        File dir = new File("fileio-test-dir");
        delete(dir);
        System.out.println(dir.exists() + " " + dir.mkdir() + " " + dir.isDirectory() + " " + dir.mkdir());

        File data = new File(dir, "data.txt");
        System.out.println(data.getName() + " " + data.getParentFile().getName() + " " + data.exists());
        System.out.println(data.getPath() + " " + new File("a//b/").getPath() + " " + new File("/x").getParent());

        FileOutputStream out = new FileOutputStream(data);
        out.write("hello\nworld\n".getBytes("US-ASCII"));
        out.close();
        System.out.println(data.exists() + " " + data.isFile() + " " + data.length());

        FileInputStream in = new FileInputStream(data);
        System.out.println(in.available());
        ByteArrayOutputStream all = new ByteArrayOutputStream();
        int b;
        while ((b = in.read()) >= 0) all.write(b);
        in.close();
        System.out.println(all.toString("US-ASCII").replace("\n", "|"));

        FileWriter writer = new FileWriter(data, true);
        writer.write("more text");
        writer.close();
        BufferedReader reader = new BufferedReader(new FileReader(data));
        String line;
        while ((line = reader.readLine()) != null) System.out.println("line: " + line);
        reader.close();

        RandomAccessFile raf = new RandomAccessFile(data, "rw");
        raf.seek(0);
        raf.writeInt(0x12345678);
        raf.writeLong(-2L);
        raf.writeUTF("tj");
        raf.seek(0);
        System.out.println(Integer.toHexString(raf.readInt()) + " " + raf.readLong() + " " + raf.readUTF());
        System.out.println(raf.getFilePointer() + " " + raf.length());
        raf.seek(2);
        System.out.println(raf.read() + " " + raf.skipBytes(3) + " " + raf.getFilePointer());
        raf.close();

        File copy = new File(dir, "copy.bin");
        System.out.println(copy.createNewFile() + " " + copy.createNewFile() + " " + copy.length());
        System.out.println(copy.renameTo(new File(dir, "moved.bin")) + " " + copy.exists());

        String[] names = dir.list();
        Arrays.sort(names);
        System.out.println(Arrays.toString(names));
        System.out.println(data.list() == null);
        File sub = new File(dir, "a/b/c");
        System.out.println(sub.mkdirs() + " " + sub.isDirectory());

        try {
            new FileInputStream(new File(dir, "missing.txt"));
        } catch (java.io.FileNotFoundException e) {
            System.out.println("not found");
        }
        try {
            new RandomAccessFile(data, "x");
        } catch (IllegalArgumentException e) {
            System.out.println("bad mode");
        }

        File f1 = new File("p/q");
        File f2 = new File(new File("p"), "q");
        System.out.println(f1.equals(f2) + " " + f1.compareTo(new File("p/r")) + " " + f1.getName());
        System.out.println(new File("/tmp/x.txt").isAbsolute() + " " + new File("rel.txt").isAbsolute());

        InputStream empty = new FileInputStream(new File(dir, "moved.bin"));
        System.out.println(empty.read() + " " + empty.available());
        empty.close();

        delete(dir);
        System.out.println(dir.exists());
    }
}
