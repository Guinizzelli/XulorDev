import java.io.*;
import java.nio.file.*;
import java.util.*;
import javax.lang.model.SourceVersion;

/** Immutable snapshot of each project, read on the watcher thread. */
final class Projects {
    static final String SDK = "1";
    record Source(String id, String main, String version, Map<String,String> units, String revision, Path location) {}
    record Scan(Map<String,Source> sources, Map<String,Exception> broken) {}

    static String read(Path file) throws IOException {
        if (Files.isSymbolicLink(file) || !Files.isRegularFile(file, LinkOption.NOFOLLOW_LINKS))
            throw new IOException("Cannot read file " + file);
        return Files.readString(file).replaceFirst("^\uFEFF", "");
    }

    static String id(String value) {
        if (!value.matches("[A-Za-z][A-Za-z0-9_]*") || !SourceVersion.isName(value))
            throw new IllegalArgumentException("Invalid ID " + value);
        return value;
    }

    static Scan scan(Path dir) throws IOException {
        var sources = new TreeMap<String,Source>();
        var broken = new TreeMap<String,Exception>();
        var names = new HashMap<String,String>();
        try (var stream = Files.list(dir)) {
            for (Path path : stream.sorted().toList()) {
                String file = path.getFileName().toString();
                boolean single = file.endsWith(".java");
                if (!single && !Files.exists(path.resolve("mod.properties"), LinkOption.NOFOLLOW_LINKS)) continue;
                String name = single ? file.substring(0,file.length()-5) : file;
                try {
                    id(name);
                    if (Files.isSymbolicLink(path)) throw new IOException("Symbolic links are not allowed " + path);
                    if (Files.exists(dir.resolve(name+".disabled"))) continue;
                    String other = names.putIfAbsent(name.toLowerCase(Locale.ROOT),name);
                    if (other != null) {
                        var error = new IOException("Duplicate ID " + name);
                        broken.put(other,error);
                        sources.remove(other);
                        throw error;
                    }
                    Path force = dir.resolve(name+".reload");
                    String revision = Files.exists(force) ? read(force) : "";
                    var units = new TreeMap<String,String>();
                    String main = name, version = "local";
                    if (single) units.put(file,read(path));
                    else {
                        String manifest = read(path.resolve("mod.properties"));
                        var p = new Properties();
                        p.load(new StringReader(manifest));
                        for (String key : p.stringPropertyNames())
                            if (!Set.of("id","main","version","sdk").contains(key)) throw new IOException("Unknown key " + key);
                        if (!name.equals(p.getProperty("id"))) throw new IOException("Project ID does not match directory " + name);
                        if (!SDK.equals(p.getProperty("sdk"))) throw new IOException("Incompatible SDK for " + name);
                        main = p.getProperty("main","");
                        version = p.getProperty("version","");
                        if (!version.matches("[0-9]+[.][0-9]+[.][0-9]+") || !SourceVersion.isName(main))
                            throw new IOException("Invalid version or entry point " + path);
                        Path src = path.resolve("src");
                        try (var files = Files.walk(src)) {
                            for (Path unit : files.sorted().toList()) {
                                if (Files.isSymbolicLink(unit)) throw new IOException("Symbolic links are not allowed " + unit);
                                if (!unit.toString().endsWith(".java")) continue;
                                String relative = src.relativize(unit).toString().replace('\\','/');
                                if (!relative.matches("([A-Za-z0-9_]+/)*[A-Za-z0-9_]+[.]java"))
                                    throw new IOException("Invalid source path " + relative);
                                units.put(relative, read(unit));
                            }
                        }
                        if (!units.containsKey(main.replace('.','/')+".java")) throw new IOException("Missing source file " + main);
                        revision += "\n" + manifest;
                    }
                    sources.put(name,new Source(name,main,version,Collections.unmodifiableMap(units),revision,path));
                } catch (Exception error) { broken.put(name,error); }
            }
        }
        return new Scan(sources,broken);
    }
}
