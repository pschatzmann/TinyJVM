// Build and embedding tools of TinyJVM (they replace the former Python tools).
//
//   java tools/Tools.java <command> [options]
//
// Needs JDK 11 or newer (the source-file launcher); javac is used for the Java sources.
//
// Commands:
//   class2header   embed .class files into a C++ header: C arrays, or --asm for a .S file with the bytes
//   closure        print the class files a program can load, from its entry classes
//   check-closure  run a program on its own closure (CTest checks every test this way)
//   embed-app      embed only the classes a program reaches (a per-program header)
//   classes        compile lib/java into bin/classes (the library classes, shared by the sketches)
//   tzdb           generate src/tinyjvm/TzdbData.h from the ThreeTen-Backport jar
//   sketches       build the Arduino sketches under examples/ (--compile FQBN, --upload PORT; see the wiki page Build-and-flash: https://github.com/pschatzmann/TinyJVM/wiki/Build-and-flash)
//   vendor-closure list the dependency closure of Java sources in a tree
//   ui-click       click inside the desktop GUI window (X11, for manual checks)

import java.io.DataInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.net.URL;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.nio.file.StandardCopyOption;
import java.security.MessageDigest;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeMap;
import java.util.TreeSet;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.stream.Collectors;
import java.util.stream.Stream;
import java.util.zip.ZipEntry;
import java.util.zip.ZipFile;

public final class Tools {
    // Library classes the VM loads by name from its C++ sources, which the closure of an entry class does not see.
    // java/lang/CaseInsensitiveOrder is needed by every program (String's static initializer). Others (the regex
    // and stream classes, for example) pull in a lot of library code, so they are not listed: a program that needs
    // one of them must reach it from its own code, or the class must be added here.
    static final List<String> RUNTIME_CLASSES = List.of("java/lang/CaseInsensitiveOrder");
    // Every sketch that runs Java includes this header; the tool generates it for each sketch.
    static final String HEADER = "JavaClasses";
    static final String MAVEN = "https://repo1.maven.org/maven2";

    private Tools() {
    }

    public static void main(String[] args) throws Exception {
        if (args.length == 0) {
            usage();
            return;
        }
        String[] rest = Arrays.copyOfRange(args, 1, args.length);
        switch (args[0]) {
            case "class2header": class2headerCommand(rest); break;
            case "closure": closureCommand(rest); break;
            case "check-closure": System.exit(checkClosureCommand(rest)); break;
            case "embed-app": embedAppCommand(rest); break;
            case "classes": classesCommand(rest); break;
            case "tzdb": tzdbCommand(rest); break;
            case "sketches": sketchesCommand(rest); break;
            case "vendor-closure": vendorClosureCommand(rest); break;
            case "ui-click": uiClickCommand(rest); break;
            default: usage(); System.exit(2);
        }
    }

    static void usage() {
        System.err.println("usage: java tools/Tools.java <class2header|closure|check-closure|embed-app|classes|tzdb|"
                + "sketches|vendor-closure|ui-click> [options]");
        System.err.println("  see the header of tools/Tools.java and the wiki page Build-and-flash: https://github.com/pschatzmann/TinyJVM/wiki/Build-and-flash");
    }

    // ---- The repository ----------------------------------------------------------------------------------

    /** The repository root: the nearest directory above the working directory that has tools/Tools.java. */
    static Path root() {
        Path p = Paths.get("").toAbsolutePath();
        for (; p != null; p = p.getParent()) {
            if (Files.exists(p.resolve("tools/Tools.java")) && Files.isDirectory(p.resolve("lib/java"))) {
                return p;
            }
        }
        throw new IllegalStateException("run the tools from the TinyJVM repository");
    }

    static Path binClasses() {
        return root().resolve("bin/classes");
    }

    // ---- Options -----------------------------------------------------------------------------------------

    /** Command-line options: flags (no value) and options with one value (repeatable). */
    static final class Opts {
        final Map<String, List<String>> values = new LinkedHashMap<>();
        final Set<String> flags = new HashSet<>();
        final List<String> positional = new ArrayList<>();

        static Opts parse(String[] args, Set<String> flagNames, Set<String> valueNames) {
            Opts o = new Opts();
            for (int i = 0; i < args.length; i++) {
                String a = args[i];
                if (flagNames.contains(a)) {
                    o.flags.add(a);
                } else if (valueNames.contains(a)) {
                    if (i + 1 >= args.length) throw new IllegalArgumentException(a + " needs a value");
                    o.values.computeIfAbsent(a, k -> new ArrayList<>()).add(args[++i]);
                } else if (a.startsWith("-")) {
                    throw new IllegalArgumentException("unknown option " + a);
                } else {
                    o.positional.add(a);
                }
            }
            return o;
        }

        String one(String key) {
            List<String> v = values.get(key);
            return v == null ? null : v.get(v.size() - 1);
        }

        List<String> all(String key) {
            return values.getOrDefault(key, Collections.emptyList());
        }

        boolean flag(String key) {
            return flags.contains(key);
        }
    }

    // ---- Class files -------------------------------------------------------------------------------------

    /** The internal names of the classes a class file refers to (its CONSTANT_Class entries). */
    static Set<String> classRefs(byte[] data) throws IOException {
        DataInputStream in = new DataInputStream(new java.io.ByteArrayInputStream(data));
        if (in.readInt() != 0xCAFEBABE) throw new IOException("not a class file");
        in.readUnsignedShort();
        in.readUnsignedShort();
        int count = in.readUnsignedShort();
        Map<Integer, String> utf8 = new LinkedHashMap<>();
        List<Integer> classNameIndex = new ArrayList<>();
        for (int i = 1; i < count; i++) {
            int tag = in.readUnsignedByte();
            switch (tag) {
                case 1: {  // Utf8
                    int n = in.readUnsignedShort();
                    byte[] b = new byte[n];
                    in.readFully(b);
                    utf8.put(i, new String(b, StandardCharsets.UTF_8));
                    break;
                }
                case 7:  // Class
                    classNameIndex.add(in.readUnsignedShort());
                    break;
                case 8: case 16: case 19: case 20:  // String, MethodType, Module, Package
                    in.readUnsignedShort();
                    break;
                case 9: case 10: case 11: case 12: case 17: case 18:  // refs, NameAndType, Dynamic, InvokeDynamic
                case 3: case 4:  // Integer, Float
                    in.readInt();
                    break;
                case 15:  // MethodHandle
                    in.readUnsignedByte();
                    in.readUnsignedShort();
                    break;
                case 5: case 6:  // Long, Double: two entries
                    in.readLong();
                    i++;
                    break;
                default:
                    throw new IOException("unknown constant pool tag " + tag);
            }
        }
        Set<String> names = new TreeSet<>();
        for (int idx : classNameIndex) {
            String name = utf8.getOrDefault(idx, "");
            if (name.startsWith("[")) {  // an array: keep the element class, if any
                String element = name.replaceFirst("^\\[+", "");
                if (element.startsWith("L") && element.endsWith(";")) {
                    names.add(element.substring(1, element.length() - 1));
                }
            } else {
                names.add(name);
            }
        }
        return names;
    }

    /** The internal name of a class file under a root: com/example/Foo for root/com/example/Foo.class. */
    static String internalName(Path file, Path root) {
        String rel = root.relativize(file).toString().replace('\\', '/');
        return rel.endsWith(".class") ? rel.substring(0, rel.length() - ".class".length()) : rel;
    }

    /** All the class files under the roots, by internal name (the first root that has a name wins). */
    static Map<String, Path> index(List<Path> roots) throws IOException {
        Map<String, Path> index = new LinkedHashMap<>();
        for (Path root : roots) {
            if (!Files.isDirectory(root)) continue;
            List<Path> files;
            try (Stream<Path> s = Files.walk(root)) {
                files = s.filter(p -> Files.isRegularFile(p) && p.toString().endsWith(".class"))
                        .sorted().collect(Collectors.toList());
            }
            for (Path f : files) {
                index.putIfAbsent(internalName(f, root), f);
            }
        }
        return index;
    }

    /** The classes a program can load, from its entry classes: every class reached through the constant pools.
     *  Classes that are not found under the roots (the JDK and TinyJVM built-ins) are ignored. */
    static Map<String, Path> closure(List<Path> roots, List<String> entries) throws IOException {
        Map<String, Path> index = index(roots);
        Map<String, Path> seen = new TreeMap<>();
        List<String> todo = new ArrayList<>(entries);
        while (!todo.isEmpty()) {
            String name = todo.remove(todo.size() - 1);
            if (seen.containsKey(name) || !index.containsKey(name)) continue;
            Path path = index.get(name);
            seen.put(name, path);
            for (String ref : classRefs(Files.readAllBytes(path))) {
                if (!seen.containsKey(ref)) todo.add(ref);
            }
        }
        return seen;
    }

    /** The internal names of all class files under the roots. */
    static List<String> allClasses(List<Path> roots) throws IOException {
        return new ArrayList<>(index(roots).keySet());
    }

    // ---- The header writer -------------------------------------------------------------------------------

    static final class Entry {
        final String name;
        final byte[] data;

        Entry(String name, byte[] data) {
            this.name = name;
            this.data = data;
        }
    }

    /** Loads class files as entries: names relative to root, or the bare file names when root is null. */
    static List<Entry> loadEntries(List<Path> files, Path root) throws IOException {
        List<Entry> out = new ArrayList<>();
        for (Path f : files) {
            String name;
            if (root != null) {
                name = internalName(f, root);
            } else {
                String base = f.getFileName().toString();
                name = base.substring(0, base.length() - ".class".length());
            }
            out.add(new Entry(name, Files.readAllBytes(f)));
        }
        return out;
    }

    /** The symbol prefix of an output file: its base name with the non-identifier characters replaced. */
    static String symbolPrefix(String output) {
        String base = Paths.get(output).getFileName().toString();
        int dot = base.lastIndexOf('.');
        if (dot > 0) base = base.substring(0, dot);
        StringBuilder sb = new StringBuilder();
        for (char c : base.toCharArray()) {
            sb.append(Character.isLetterOrDigit(c) || c == '_' ? c : '_');
        }
        String sym = sb.toString();
        return sym.isEmpty() || Character.isDigit(sym.charAt(0)) ? "_" + sym : sym;
    }

    /** The symbol of a class: prefix_ followed by the class name ("java/lang/Object" -> prefix_java_lang_Object). */
    static String classSymbol(String prefix, String name) {
        return prefix + "_" + name.replaceAll("[^A-Za-z0-9_]", "_");
    }

    static String hexBytes(byte[] data, int from, int to) {
        StringBuilder sb = new StringBuilder();
        for (int i = from; i < to; i++) {
            if (i > from) sb.append(", ");
            sb.append(String.format("0x%02x", data[i] & 0xFF));
        }
        return sb.toString();
    }

    static void writeAsm(Path path, String prefix, List<Entry> entries) throws IOException {
        List<String> out = new ArrayList<>();
        out.add("/* Generated by tools/Tools.java class2header - do not edit. */");
        for (Entry e : entries) {
            String sym = classSymbol(prefix, e.name);
            // One section per class: the linker's --gc-sections then drops the classes that the program does not
            // reference, as the C compiler drops unused arrays.
            out.add("    .section .rodata." + sym + ",\"a\",%progbits");
            out.add("    .balign 4");
            out.add("    .global " + sym);
            out.add("    .type " + sym + ", %object");
            out.add(sym + ":");
            for (int j = 0; j < e.data.length; j += 16) {
                out.add("    .byte " + hexBytes(e.data, j, Math.min(j + 16, e.data.length)));
            }
            out.add("    .size " + sym + ", . - " + sym);
        }
        out.add("    .section .note.GNU-stack,\"\",%progbits");
        write(path, out);
    }

    /** Writes the header (and with asm, the .S file beside it). The header declares what the .S file defines. */
    static void class2header(List<Entry> entries, Path output, String namespace, boolean asm) throws IOException {
        String prefix = symbolPrefix(output.toString());
        String fileName = output.getFileName().toString();
        String guard = "TJVM_" + fileName.toUpperCase().replace('.', '_').replace('-', '_');
        List<String> ns = namespace == null ? List.<String>of() : Arrays.asList(namespace.split("::"));
        List<String> out = new ArrayList<>();
        out.add("// Generated by tools/Tools.java class2header - do not edit.");
        out.add("#ifndef " + guard);
        out.add("#define " + guard);
        out.add("");
        out.add("#include \"tinyjvm/Sources.h\"");
        out.add("#ifndef PROGMEM");
        out.add("#define PROGMEM");
        out.add("#endif");
        out.add("");
        for (String part : ns) out.add("namespace " + part + " {");
        out.add("");
        List<String> syms = new ArrayList<>();
        for (Entry e : entries) syms.add(classSymbol(prefix, e.name));
        List<String> tableData = syms;
        List<String> tableSize = new ArrayList<>();
        if (asm) {
            String asmPath = stripExtension(output.toString()) + ".S";
            writeAsm(Paths.get(asmPath), prefix, entries);
            // The symbols are defined in the .S file, with C linkage so that they match.
            out.add("extern \"C\" {");
            for (String sym : syms) out.add("extern const uint8_t " + sym + "[];");
            out.add("}");
            for (int i = 0; i < entries.size(); i++) {
                out.add("static const size_t " + syms.get(i) + "_size = " + entries.get(i).data.length + ";");
                tableSize.add(syms.get(i) + "_size");
            }
            out.add("");
        } else {
            for (int i = 0; i < entries.size(); i++) {
                Entry e = entries.get(i);
                out.add("static const uint8_t " + syms.get(i) + "[] PROGMEM = {");
                for (int j = 0; j < e.data.length; j += 16) {
                    out.add("  " + hexBytes(e.data, j, Math.min(j + 16, e.data.length)) + ",");
                }
                out.add("};");
                out.add("");
                tableSize.add("sizeof(" + syms.get(i) + ")");
            }
        }
        out.add("static const TinyJVM::ArrayClassSource::Entry kClassTable[] = {");
        for (int i = 0; i < entries.size(); i++) {
            out.add("  {\"" + entries.get(i).name + "\", " + tableData.get(i) + ", " + tableSize.get(i) + "},");
        }
        out.add("};");
        out.add("static const size_t kClassCount = " + entries.size() + ";");
        if (!ns.isEmpty()) {
            out.add("");
            out.add("// The embedded classes, ready for vm.addClassSource().");
            out.add("inline TinyJVM::ArrayClassSource& source() {");
            out.add("  static TinyJVM::ArrayClassSource instance(kClassTable, kClassCount);");
            out.add("  return instance;");
            out.add("}");
        }
        for (int i = ns.size() - 1; i >= 0; i--) out.add("}  // namespace " + ns.get(i));
        out.add("");
        out.add("#endif  // " + guard);
        write(output, out);
        System.err.println("wrote " + output + " with " + entries.size() + " classes");
    }

    static String stripExtension(String path) {
        int slash = Math.max(path.lastIndexOf('/'), path.lastIndexOf('\\'));
        int dot = path.lastIndexOf('.');
        return dot > slash + 1 ? path.substring(0, dot) : path;
    }

    static void write(Path path, List<String> lines) throws IOException {
        if (path.getParent() != null) Files.createDirectories(path.getParent());
        Files.write(path, (String.join("\n", lines) + "\n").getBytes(StandardCharsets.UTF_8));
    }

    // ---- Commands ----------------------------------------------------------------------------------------

    static void class2headerCommand(String[] args) throws IOException {
        Opts o = Opts.parse(args, Set.of("--asm"), Set.of("-o", "--root", "--namespace"));
        String output = o.one("-o");
        if (output == null || o.positional.isEmpty()) {
            throw new IllegalArgumentException("usage: class2header -o OUTPUT [--root DIR] [--namespace NS] [--asm] CLASSES...");
        }
        Path root = o.one("--root") == null ? null : Paths.get(o.one("--root"));
        List<Path> files = o.positional.stream().map(Paths::get).collect(Collectors.toList());
        class2header(loadEntries(files, root), Paths.get(output), o.one("--namespace"), o.flag("--asm"));
    }

    static void closureCommand(String[] args) throws IOException {
        Opts o = Opts.parse(args, Set.of(), Set.of("--classpath"));
        if (o.all("--classpath").isEmpty() || o.positional.isEmpty()) {
            throw new IllegalArgumentException("usage: closure --classpath DIR [--classpath DIR2] ENTRY...");
        }
        Map<String, Path> found = closure(paths(o.all("--classpath")), o.positional);
        for (String name : found.keySet()) System.out.println(found.get(name));
        System.err.println("# " + found.size() + " classes");
    }

    static int checkClosureCommand(String[] args) throws IOException, InterruptedException {
        Opts o = Opts.parse(args, Set.of(), Set.of("--classpath", "--runner", "--main", "--expect", "--keep"));
        String classpath = o.one("--classpath");
        String main = o.one("--main");
        if (classpath == null || o.one("--runner") == null || main == null) {
            throw new IllegalArgumentException("usage: check-closure --classpath DIR --runner RUNNER --main NAME "
                    + "[--expect FILE] [--keep PREFIX]...");
        }
        List<String> entries = new ArrayList<>(List.of(main));
        for (String prefix : o.all("--keep")) {
            for (String n : allClasses(List.of(Paths.get(classpath)))) {
                if (n.startsWith(prefix)) entries.add(n);
            }
        }
        Map<String, Path> found = closure(List.of(Paths.get(classpath)), entries);
        Path tmp = Files.createTempDirectory("closure-");
        try {
            for (Map.Entry<String, Path> e : found.entrySet()) {
                Path dst = tmp.resolve(e.getKey() + ".class");
                Files.createDirectories(dst.getParent());
                Files.copy(e.getValue(), dst, StandardCopyOption.REPLACE_EXISTING);
            }
            List<String> cmd = new ArrayList<>(List.of(o.one("--runner"), "--classes", tmp.toString(), "--main", main));
            if (o.one("--expect") != null) {
                cmd.addAll(List.of("--expect", o.one("--expect")));
            }
            int code = new ProcessBuilder(cmd).inheritIO().start().waitFor();
            System.err.println("closure of " + main + ": " + found.size() + " classes");
            return code;
        } finally {
            deleteTree(tmp);
        }
    }

    static void embedAppCommand(String[] args) throws IOException, InterruptedException {
        Opts o = Opts.parse(args, Set.of("--asm"), Set.of("--classpath", "--entry", "--keep", "--namespace", "-o"));
        List<String> classpath = o.all("--classpath");
        if (classpath.isEmpty() || o.all("--entry").isEmpty() || o.one("-o") == null) {
            throw new IllegalArgumentException("usage: embed-app --classpath DIR --entry NAME [--keep PREFIX] "
                    + "[--namespace NS] [--asm] -o OUTPUT");
        }
        List<String> entries = new ArrayList<>(o.all("--entry"));
        for (String prefix : o.all("--keep")) {
            for (String cp : classpath) {
                for (String n : allClasses(List.of(Paths.get(cp)))) {
                    if (n.startsWith(prefix)) entries.add(n);
                }
            }
        }
        Map<String, Path> found = closure(paths(classpath), entries);
        if (found.isEmpty()) throw new IllegalStateException("no classes found for the entry points");
        Path tmp = Files.createTempDirectory("embed-");
        try {
            List<Path> files = new ArrayList<>();
            for (Map.Entry<String, Path> e : found.entrySet()) {
                Path dst = tmp.resolve(e.getKey() + ".class");
                Files.createDirectories(dst.getParent());
                Files.copy(e.getValue(), dst, StandardCopyOption.REPLACE_EXISTING);
                files.add(dst);
            }
            String ns = o.one("--namespace") == null ? "TinyJVM::App" : o.one("--namespace");
            class2header(loadEntries(files, tmp), Paths.get(o.one("-o")), ns, o.flag("--asm"));
        } finally {
            deleteTree(tmp);
        }
        System.err.println(found.size() + " classes -> " + o.one("-o"));
    }

    static void classesCommand(String[] args) throws IOException, InterruptedException {
        Opts o = Opts.parse(args, Set.of(), Set.of("--out"));
        Path out = o.one("--out") == null ? binClasses() : Paths.get(o.one("--out"));
        compileLibrary(out);
        System.out.println(countClasses(out) + " classes -> " + out);
    }

    static void tzdbCommand(String[] args) throws IOException {
        Opts o = Opts.parse(args, Set.of(), Set.of("--jar"));
        if (o.one("--jar") == null) throw new IllegalArgumentException("usage: tzdb --jar threetenbp-1.7.5.jar");
        byte[] data;
        try (ZipFile z = new ZipFile(o.one("--jar"))) {
            ZipEntry e = z.getEntry("org/threeten/bp/TZDB.dat");
            if (e == null) throw new IOException("org/threeten/bp/TZDB.dat not in the jar");
            try (InputStream in = z.getInputStream(e)) {
                data = in.readAllBytes();
            }
        }
        List<String> lines = new ArrayList<>(List.of(
                "// Generated by tools/Tools.java tzdb from ThreeTen-Backport's TZDB.dat (IANA time-zone database).",
                "// Do not edit. Enabled with -DTJVM_WITH_TZDB (see README).",
                "#pragma once",
                "",
                "#include <stddef.h>",
                "#include <stdint.h>",
                "",
                "namespace TinyJVM {",
                "namespace ClassLib {",
                "",
                "static const size_t kTzdbSize = " + data.length + ";",
                "static const uint8_t kTzdbData[" + data.length + "] = {"));
        for (int i = 0; i < data.length; i += 16) {
            lines.add("  " + hexBytes(data, i, Math.min(i + 16, data.length)) + ",");
        }
        lines.addAll(List.of("};", "", "}  // namespace ClassLib", "}  // namespace TinyJVM", ""));
        Path out = root().resolve("src/tinyjvm/TzdbData.h");
        Files.createDirectories(out.getParent());
        Files.write(out, String.join("\n", lines).getBytes(StandardCharsets.UTF_8));
        System.out.println("TZDB.dat: " + data.length + " bytes -> " + root().relativize(out));
    }

    static void vendorClosureCommand(String[] args) throws IOException {
        Opts o = Opts.parse(args, Set.of(), Set.of("--tree", "--shim"));
        if (o.all("--tree").isEmpty() || o.positional.isEmpty()) {
            throw new IllegalArgumentException("usage: vendor-closure --tree SRC_ROOT [--shim PREFIX] CLASS...");
        }
        Map<String, String> sources = javaIndex(paths(o.all("--tree")));
        List<String> shim = o.all("--shim");
        Set<String> seen = new TreeSet<>();
        Set<String> external = new TreeSet<>();
        List<String> todo = new ArrayList<>(o.positional);
        while (!todo.isEmpty()) {
            String name = todo.remove(todo.size() - 1);
            if (seen.contains(name)) continue;
            // Shimmed classes are provided by TinyJVM itself: never followed.
            boolean shimmed = shim.stream().anyMatch(name::startsWith);
            if (!sources.containsKey(name) || shimmed) {
                external.add(name);
                continue;
            }
            seen.add(name);
            for (String ref : javaReferences(sources.get(name), sources)) {
                if (!seen.contains(ref)) todo.add(ref);
            }
        }
        System.out.println("# closure: " + seen.size() + " classes");
        seen.forEach(System.out::println);
        System.out.println("# external (not in tree): " + external.size());
        external.forEach(System.out::println);
    }

    // ---- The class library and the sketches --------------------------------------------------------------

    static void compileLibrary(Path out) throws IOException, InterruptedException {
        List<String> sources;
        try (Stream<Path> s = Files.walk(root().resolve("lib/java"))) {
            sources = s.filter(p -> p.toString().endsWith(".java")).sorted()
                    .map(Path::toString).collect(Collectors.toList());
        }
        deleteTree(out);
        Files.createDirectories(out);
        List<String> cmd = new ArrayList<>(List.of("javac", "--release", "8", "-nowarn", "-g:none",
                "-encoding", "UTF-8", "-d", out.toString()));
        cmd.addAll(sources);
        run(cmd);
    }

    static long countClasses(Path dir) throws IOException {
        try (Stream<Path> s = Files.walk(dir)) {
            return s.filter(p -> p.toString().endsWith(".class")).count();
        }
    }

    static void sketchesCommand(String[] args) throws Exception {
        Opts o = Opts.parse(args, Set.of("--c", "--desktop"), Set.of("--compile", "--upload"));
        if (o.one("--upload") != null && o.one("--compile") == null) {
            throw new IllegalArgumentException("--upload needs --compile FQBN (the board to flash)");
        }
        List<String[]> found = sketches(o.positional);
        if (found.isEmpty()) throw new IllegalStateException("no example is a sketch");
        compileLibrary(binClasses());
        List<String> failed = new ArrayList<>();
        for (String[] s : found) {
            try {
                buildSketch(s[0], root().resolve("examples").resolve(s[0]), s[1], !o.flag("--c"),
                        o.one("--compile"), o.flag("--desktop"), o.one("--upload"));
            } catch (CommandFailed e) {
                System.err.println(s[0] + ": build failed");
                failed.add(s[0]);
            }
        }
        if (!failed.isEmpty()) {
            System.err.println("failed: " + String.join(", ", failed));
            System.exit(1);
        }
    }

    /** The sketches: (name, entry classes separated by commas) for each example whose .ino includes JavaClasses.h. */
    static List<String[]> sketches(List<String> names) throws IOException {
        List<String[]> out = new ArrayList<>();
        Path examples = root().resolve("examples");
        Pattern include = Pattern.compile("#include\\s*\"" + HEADER + "\\.h\"");
        List<Path> dirs;
        try (Stream<Path> s = Files.list(examples)) {
            dirs = s.filter(Files::isDirectory).sorted().collect(Collectors.toList());
        }
        for (Path d : dirs) {
            String name = d.getFileName().toString();
            Path ino = d.resolve(name + ".ino");
            if (!Files.isRegularFile(ino) || (!names.isEmpty() && !names.contains(name))) continue;
            if (!include.matcher(new String(Files.readAllBytes(ino), StandardCharsets.UTF_8)).find()) continue;
            // Every Java source of the folder is an entry class: a sketch can embed several programs (UiDemo).
            List<String> entries = new ArrayList<>();
            for (Path p : javaSources(d)) {
                String f = p.getFileName().toString();
                entries.add(f.substring(0, f.length() - ".java".length()));
            }
            if (entries.isEmpty()) throw new IllegalStateException(name + ": a sketch has at least one Java source");
            out.add(new String[] {name, String.join(",", entries)});
        }
        return out;
    }

    /** The Java sources of a sketch folder: its .java files, next to the .ino. */
    static List<Path> javaSources(Path dir) throws IOException {
        try (Stream<Path> s = Files.list(dir)) {
            return s.filter(p -> Files.isRegularFile(p) && p.toString().endsWith(".java")).sorted()
                    .collect(Collectors.toList());
        }
    }

    static void buildSketch(String name, Path d, String base /* the entry classes, comma separated */, boolean asm, String fqbn, boolean desktop, String upload)
            throws IOException, InterruptedException {
        Path build = d.resolve("build");
        // The downloaded jars are kept between builds.
        Path kept = Files.createTempDirectory(name + "-deps-");
        if (Files.isDirectory(build.resolve("deps"))) move(build.resolve("deps"), kept.resolve("deps"));
        deleteTree(build);
        if (Files.isDirectory(kept.resolve("deps"))) {
            Files.createDirectories(build);
            move(kept.resolve("deps"), build.resolve("deps"));
        }
        deleteTree(kept);
        Dependencies deps = fetchDependencies(d, build);

        Path tmp = Files.createTempDirectory(name + "-compile-");
        Path classes = build.resolve("classes");
        Path sketch = build.resolve(name);
        Files.createDirectories(classes);
        Files.createDirectories(sketch);
        try {
            // The sketch's own classes, against the library classes and the dependencies.
            List<String> cmd = new ArrayList<>(List.of("javac", "--release", "8", "-nowarn", "-g:none",
                    "-encoding", "UTF-8", "-cp", joinPath(binClasses(), deps.jars), "-d", tmp.toString()));
            for (Path p : javaSources(d)) cmd.add(p.toString());
            run(cmd);

            // The classes the entry classes can load, copied under their names.
            List<String> bases = List.of(base.split(","));
            List<String> entries = new ArrayList<>(bases);
            for (String n : RUNTIME_CLASSES) {
                if (Files.isRegularFile(binClasses().resolve(n + ".class"))) entries.add(n);
            }
            List<Path> classpath = new ArrayList<>(List.of(tmp, binClasses()));
            classpath.addAll(deps.classDirs);
            Map<String, Path> found = closure(classpath, entries);
            for (String b : bases) {
                if (!found.containsKey(b)) throw new IllegalStateException(name + ": class " + b + " was not compiled");
            }
            for (Map.Entry<String, Path> e : found.entrySet()) {
                Path dst = classes.resolve(e.getKey() + ".class");
                Files.createDirectories(dst.getParent());
                Files.copy(e.getValue(), dst, StandardCopyOption.REPLACE_EXISTING);
            }
            List<Path> classFiles = new ArrayList<>();
            for (String n : found.keySet()) classFiles.add(classes.resolve(n + ".class"));

            if (asm) {
                // One assembler file per class, beside its class file. The symbols are named after the header
                // (JavaClasses.h), so every file has the names the sketch's header declares.
                for (String n : found.keySet()) {
                    Path one = Files.createTempDirectory(name + "-asm-");
                    try {
                        class2header(loadEntries(List.of(classes.resolve(n + ".class")), classes),
                                one.resolve(HEADER + ".h"), null, true);
                        move(one.resolve(HEADER + ".S"), classes.resolve(n + ".S"));
                    } finally {
                        deleteTree(one);
                    }
                }
                // The entry file of the sketch only includes the per-class files.
                StringBuilder sb = new StringBuilder("/* Generated by tools/Tools.java sketches - do not edit. */\n");
                for (String n : found.keySet()) {
                    sb.append("    .include \"").append(classes.resolve(n + ".S")).append("\"\n");
                }
                Files.write(classes.resolve(HEADER + ".S"), sb.toString().getBytes(StandardCharsets.UTF_8));
            }

            // The header for the sketch: all the classes in one. Its assembler output is not used (the .S above is).
            Path one = Files.createTempDirectory(name + "-header-");
            try {
                class2header(loadEntries(classFiles, classes), one.resolve(HEADER + ".h"), null, asm);
                Files.copy(one.resolve(HEADER + ".h"), sketch.resolve(HEADER + ".h"),
                        StandardCopyOption.REPLACE_EXISTING);
            } finally {
                deleteTree(one);
            }
            if (desktop) buildDesktop(name, d, build, classes, classFiles);
            if (asm) {
                // The Arduino build compiles the .S of the sketch folder, so the folder gets a file that includes
                // the data.
                Files.write(sketch.resolve(HEADER + ".S"), ("/* Generated by tools/Tools.java sketches - do not edit. */\n"
                        + "    .include \"" + classes.resolve(HEADER + ".S") + "\"\n").getBytes(StandardCharsets.UTF_8));
            }

            // The Arduino sketch folder: symlinks to the .ino and the other sketch files, and the generated files.
            link(d.resolve(name + ".ino"), sketch.resolve(name + ".ino"));
            List<Path> others;
            try (Stream<Path> s = Files.list(d)) {
                others = s.filter(Files::isRegularFile).sorted().collect(Collectors.toList());
            }
            for (Path p : others) {
                String f = p.getFileName().toString();
                // The sources and the dependency list of the sketch are not part of the Arduino build.
                if (!f.endsWith(".ino") && !f.endsWith(".java") && !f.equals("dependencies.txt")) {
                    link(p, sketch.resolve(f));
                }
            }

            long size = 0;
            try (Stream<Path> s = Files.walk(classes)) {
                for (Path p : s.filter(p -> p.toString().endsWith(".class")).collect(Collectors.toList())) {
                    size += Files.size(p);
                }
            }
            System.out.println(name + ": " + found.size() + " classes, " + size + " bytes of class data -> "
                    + root().relativize(sketch));
            if (fqbn != null) {
                run(List.of("arduino-cli", "compile", "--fqbn", fqbn, "--library", root().toString(),
                        "--build-path", build.resolve("objects").toString(), sketch.toString()));
            }
            if (upload != null) {
                run(List.of("arduino-cli", "upload", "-p", upload, "--fqbn", fqbn,
                        "--input-dir", build.resolve("objects").toString(), sketch.toString()));
                System.out.println(name + ": uploaded to " + upload);
            }
        } finally {
            deleteTree(tmp);
        }
    }

    static void buildDesktop(String name, Path d, Path build, Path classes, List<Path> classFiles)
            throws IOException, InterruptedException {
        Path desk = build.resolve("desktop");
        deleteTree(desk);
        Files.createDirectories(desk);
        Path source = desk.resolve(name + ".cpp");
        Files.copy(d.resolve(name + ".ino"), source, StandardCopyOption.REPLACE_EXISTING);
        class2header(loadEntries(classFiles, classes), desk.resolve(HEADER + ".h"), null, false);
        run(List.of("g++", "-std=c++17", "-O1", "-DTJVM_DESKTOP", "-I", root().resolve("src").toString(),
                source.toString(), "-o", desk.resolve(name).toString()));
        System.out.println(name + ": desktop program -> " + root().relativize(desk.resolve(name)));
    }

    /** The jars of a sketch's dependencies.txt (name|Maven path|SHA-1), downloaded and checked. */
    static final class Dependencies {
        final List<Path> jars = new ArrayList<>();
        final List<Path> classDirs = new ArrayList<>();
    }

    static Dependencies fetchDependencies(Path d, Path build) throws IOException {
        Dependencies deps = new Dependencies();
        Path listing = d.resolve("dependencies.txt");
        if (!Files.isRegularFile(listing)) return deps;
        Path dir = build.resolve("deps");
        Files.createDirectories(dir);
        for (String line : Files.readAllLines(listing, StandardCharsets.UTF_8)) {
            line = line.trim();
            if (line.isEmpty() || line.startsWith("#")) continue;
            String[] f = line.split("\\|");
            if (f.length != 3) throw new IOException("bad line in " + listing + ": " + line);
            Path jar = dir.resolve(f[0]);
            if (!Files.isRegularFile(jar) || !sha1(jar).equals(f[2])) {
                System.out.println("+ download " + f[0]);
                try (InputStream in = new URL(MAVEN + "/" + f[1] + "/" + f[0]).openStream()) {
                    Files.copy(in, jar, StandardCopyOption.REPLACE_EXISTING);
                }
                if (!sha1(jar).equals(f[2])) throw new IOException(f[0] + ": SHA-1 does not match " + f[2]);
            }
            Path classes = dir.resolve("classes").resolve(f[0]);
            deleteTree(classes);
            try (ZipFile z = new ZipFile(jar.toFile())) {
                for (ZipEntry e : Collections.list(z.entries())) {
                    if (!e.getName().endsWith(".class")) continue;
                    Path dst = classes.resolve(e.getName());
                    Files.createDirectories(dst.getParent());
                    try (InputStream in = z.getInputStream(e)) {
                        Files.copy(in, dst, StandardCopyOption.REPLACE_EXISTING);
                    }
                }
            }
            deps.jars.add(jar);
            deps.classDirs.add(classes);
        }
        return deps;
    }

    static String sha1(Path p) throws IOException {
        try {
            StringBuilder sb = new StringBuilder();
            for (byte b : MessageDigest.getInstance("SHA-1").digest(Files.readAllBytes(p))) {
                sb.append(String.format("%02x", b & 0xFF));
            }
            return sb.toString();
        } catch (java.security.NoSuchAlgorithmException e) {
            throw new IOException(e);
        }
    }

    // ---- Helpers -----------------------------------------------------------------------------------------

    /** A command that exited with an error. */
    static final class CommandFailed extends IOException {
        private static final long serialVersionUID = 1L;

        CommandFailed(String command, int code) {
            super(command + " exited with " + code);
        }
    }

    static void run(List<String> cmd) throws IOException, InterruptedException {
        System.out.println("+ " + String.join(" ", cmd));
        int code = new ProcessBuilder(cmd).inheritIO().start().waitFor();
        if (code != 0) throw new CommandFailed(cmd.get(0), code);
    }

    static String joinPath(Path first, List<Path> rest) {
        StringBuilder sb = new StringBuilder(first.toString());
        for (Path p : rest) sb.append(java.io.File.pathSeparator).append(p);
        return sb.toString();
    }

    static List<Path> paths(List<String> names) {
        return names.stream().map(Paths::get).collect(Collectors.toList());
    }

    static void link(Path target, Path link) throws IOException {
        Files.deleteIfExists(link);
        Files.createSymbolicLink(link, target.toAbsolutePath());
    }

    /** Moves a file or a directory tree. A directory is copied and then deleted, so the move also works across
     *  file systems (the temporary directories are in /tmp, the build folders in the repository). */
    static void move(Path from, Path to) throws IOException {
        if (to.getParent() != null) Files.createDirectories(to.getParent());
        if (Files.isDirectory(from)) {
            copyTree(from, to);
            deleteTree(from);
        } else {
            Files.move(from, to, StandardCopyOption.REPLACE_EXISTING);
        }
    }

    static void copyTree(Path from, Path to) throws IOException {
        List<Path> all;
        try (Stream<Path> s = Files.walk(from)) {
            all = s.sorted().collect(Collectors.toList());
        }
        for (Path p : all) {
            Path dst = to.resolve(from.relativize(p).toString());
            if (Files.isDirectory(p)) {
                Files.createDirectories(dst);
            } else {
                Files.createDirectories(dst.getParent());
                Files.copy(p, dst, StandardCopyOption.REPLACE_EXISTING);
            }
        }
    }

    /** Deletes a file or a directory tree (nothing if it does not exist). */
    static void deleteTree(Path p) throws IOException {
        if (!Files.exists(p) && !Files.isSymbolicLink(p)) return;
        if (Files.isDirectory(p) && !Files.isSymbolicLink(p)) {
            List<Path> all;
            try (Stream<Path> s = Files.walk(p)) {
                all = s.sorted(java.util.Comparator.reverseOrder()).collect(Collectors.toList());
            }
            for (Path q : all) Files.delete(q);
        } else {
            Files.delete(p);
        }
    }

    // ---- Manual GUI checks -----------------------------------------------------------------------------

    /** Clicks inside an X11 window: ui-click WINDOW_NAME X Y [X Y ...], one left click per pair. The pointer is moved
     *  with java.awt.Robot, which uses the XTest extension on X11. The window is found with xwininfo. */
    static void uiClickCommand(String[] args) throws Exception {
        if (args.length < 3 || (args.length - 1) % 2 != 0) {
            throw new IllegalArgumentException("usage: ui-click WINDOW_NAME X Y [X Y ...]");
        }
        String name = args[0];
        int[] coords = new int[args.length - 1];
        for (int i = 1; i < args.length; i++) coords[i - 1] = Integer.parseInt(args[i]);
        if (java.awt.GraphicsEnvironment.isHeadless()) {
            throw new IllegalStateException("cannot open the X display (is DISPLAY set?)");
        }
        int[] origin = windowOrigin(name);
        java.awt.Robot robot = new java.awt.Robot();
        for (int i = 0; i < coords.length; i += 2) {
            robot.mouseMove(origin[0] + coords[i], origin[1] + coords[i + 1]);
            robot.delay(200);
            robot.mousePress(java.awt.event.InputEvent.BUTTON1_DOWN_MASK);
            robot.delay(50);
            robot.mouseRelease(java.awt.event.InputEvent.BUTTON1_DOWN_MASK);
            robot.delay(300);
        }
    }

    /** The upper-left corner of the window with the given title, from xwininfo. */
    static int[] windowOrigin(String name) throws IOException, InterruptedException {
        String tree = capture("xwininfo", "-root", "-tree");
        String line = null;
        for (String l : tree.split("\\n")) {
            if (l.contains("\"" + name + "\"")) {
                line = l;
                break;
            }
        }
        if (line == null) throw new IllegalStateException("no window named " + name);
        String wid = line.trim().split("\\s+")[0];
        String info = capture("xwininfo", "-id", wid);
        return new int[] {number(info, "Absolute upper-left X:"), number(info, "Absolute upper-left Y:")};
    }

    static int number(String text, String label) {
        Matcher m = Pattern.compile(Pattern.quote(label) + "\\s+(-?\\d+)").matcher(text);
        if (!m.find()) throw new IllegalStateException("no " + label + " in the xwininfo output");
        return Integer.parseInt(m.group(1));
    }

    static String capture(String... cmd) throws IOException, InterruptedException {
        Process p = new ProcessBuilder(cmd).redirectError(ProcessBuilder.Redirect.INHERIT).start();
        String out = new String(p.getInputStream().readAllBytes(), StandardCharsets.UTF_8);
        p.waitFor();
        return out;
    }

    // ---- Vendoring (a development aid for the Harmony sources) -------------------------------------------

    static final Pattern IDENT = Pattern.compile("\\b([A-Z][A-Za-z0-9_]*)\\b");
    static final Pattern QUALIFIED = Pattern.compile("\\b((?:java|javax|org)\\.[a-z][a-z0-9_.]*\\.[A-Z][A-Za-z0-9_]*)\\b");
    static final Pattern IMPORT = Pattern.compile("^\\s*import\\s+(static\\s+)?([\\w.]+)\\s*;", Pattern.MULTILINE);
    static final Pattern PACKAGE = Pattern.compile("^\\s*package\\s+([\\w.]+)\\s*;", Pattern.MULTILINE);

    /** Java classes of the trees, by qualified name (the sources outside src/test). */
    static Map<String, String> javaIndex(List<Path> roots) throws IOException {
        Map<String, String> index = new LinkedHashMap<>();
        for (Path root : roots) {
            if (!Files.isDirectory(root)) continue;
            List<Path> files;
            try (Stream<Path> s = Files.walk(root)) {
                files = s.filter(p -> p.toString().endsWith(".java") && !p.toString().contains("/src/test/"))
                        .sorted().collect(Collectors.toList());
            }
            for (Path f : files) {
                String src = new String(Files.readAllBytes(f), StandardCharsets.UTF_8);
                Matcher m = PACKAGE.matcher(src);
                if (!m.find()) continue;
                String base = f.getFileName().toString();
                index.putIfAbsent(m.group(1) + "." + base.substring(0, base.length() - 5), f.toString());
            }
        }
        return index;
    }

    /** The classes a Java source refers to: imports, fully qualified names, and same-package names. */
    static Set<String> javaReferences(String path, Map<String, String> index) throws IOException {
        String src = new String(Files.readAllBytes(Paths.get(path)), StandardCharsets.UTF_8);
        // Comments are stripped, so that words in Javadoc do not create dependencies.
        src = src.replaceAll("(?s)/\\*.*?\\*/", "");
        src = src.replaceAll("//[^\\n]*", "");
        Matcher pm = PACKAGE.matcher(src);
        String pkg = pm.find() ? pm.group(1) : "";
        Set<String> refs = new TreeSet<>();
        Matcher im = IMPORT.matcher(src);
        while (im.find()) {
            String name = im.group(2);
            if (im.group(1) != null) name = name.substring(0, name.lastIndexOf('.'));  // static: the class part
            refs.add(name);
        }
        Matcher qm = QUALIFIED.matcher(src);
        while (qm.find()) refs.add(qm.group(1));
        Matcher idm = IDENT.matcher(src);
        while (idm.find()) {
            String candidate = pkg + "." + idm.group(1);
            if (index.containsKey(candidate)) refs.add(candidate);
        }
        return refs;
    }
}
