package sdk;

import java.io.*;
import java.util.*;
import java.util.function.*;
import java.nio.file.*;
import java.nio.charset.StandardCharsets;
import static java.nio.file.StandardCopyOption.*;
import static sdk.UI.*;

/** Local preferences only. No account data, combat progress or pairing codes. */
public final class Settings {
    private final Map<String,String> values=new LinkedHashMap<>();
    private final Map<String,String> defaults=new LinkedHashMap<>();
    private final List<Supplier<Widget>> rows=new ArrayList<>();
    private final Path file;
    private final int schema;
    private boolean recovered;
    private static String key(String id) {
        if (!id.matches("[A-Za-z0-9_-]{1,64}")) throw new IllegalArgumentException("Invalid preference key");
        return id;
    }

    public Settings(Path root,String profile,String mod,int schema,BiConsumer<Integer,Map<String,String>> migrate) throws IOException {
        if (schema<1) throw new IllegalArgumentException("schema");
        this.schema=schema;
        if (root==null) { file=null; return; }
        Path base=Files.createDirectories(root).toRealPath();
        Path dir=base;
        for (String part:List.of(key(profile),key(mod))) {
            dir=dir.resolve(part);
            if (Files.isSymbolicLink(dir)) throw new IOException("Symbolic links are not allowed");
            Files.createDirectories(dir);
            if (!dir.toRealPath().startsWith(base)) throw new IOException("Path outside settings directory");
        }
        file=dir.resolve("settings.properties");
        if (!Files.exists(file) && !Files.exists(backup())) return;
        Properties p;
        try { p=read(file); }
        catch (IOException broken) {
            recovered=true;
            try { p=read(backup()); }
            catch (IOException second) { broken.addSuppressed(second); throw broken; }
        }
        int version=Integer.parseInt(p.getProperty("_schema"));
        if (version>schema) throw new IOException("Newer version");
        p.remove("_schema");
        p.forEach((k,v)->values.put(k.toString(),v.toString()));
        if (version<schema) migrate.accept(version,values);
    }
    private Path backup() { return file.resolveSibling("settings.bak"); }
    private Properties read(Path path) throws IOException {
        if (Files.isSymbolicLink(path) || Files.size(path)>65536) throw new IOException("Invalid preferences");
        Properties p=new Properties();
        try (Reader r=Files.newBufferedReader(path)) {
            p.load(r);
            if (Integer.parseInt(p.getProperty("_schema"))<1) throw new IOException("Missing version");
        } catch (IllegalArgumentException ex) { throw new IOException("Corrupt preferences",ex); }
        return p;
    }
    private void write(Path target,Properties p) throws IOException {
        Path tmp=Files.createTempFile(file.getParent(),"settings-",".tmp");
        try {
            try (Writer out=Files.newBufferedWriter(tmp,StandardCharsets.UTF_8)) { p.store(out,null); }
            if (Files.size(tmp)>65536) throw new IOException("Preferences exceed size limit");
            Files.move(tmp,target,ATOMIC_MOVE,REPLACE_EXISTING);
        } finally { Files.deleteIfExists(tmp); }
    }
    public boolean recovered() { return recovered; }
    public void save() throws IOException {
        if (file==null) throw new IOException("Local storage is not configured");
        if (!recovered && Files.exists(file)) write(backup(),read(file));
        Properties p=new Properties();
        p.putAll(values);
        p.setProperty("_schema",Integer.toString(schema));
        write(file,p);
        recovered=false;
    }
    private void declare(String id,String fallback) {
        if (key(id).equals("_schema") || defaults.putIfAbsent(id,fallback)!=null) throw new IllegalArgumentException(id);
        values.putIfAbsent(id,fallback);
    }
    public Settings flag(String id,String label,boolean initial) {
        declare(id,Boolean.toString(initial));
        if (!Set.of("true","false").contains(values.get(id))) values.put(id,defaults.get(id));
        rows.add(()->toggle(label,enabled(id),()->values.put(id,Boolean.toString(!enabled(id)))));
        return this;
    }
    public Settings integer(String id,String label,int initial,int min,int max) {
        if (initial<min || initial>max) throw new IllegalArgumentException(id);
        declare(id,Integer.toString(initial));
        try { values.put(id,Integer.toString(Math.clamp(number(id),min,max))); }
        catch (NumberFormatException e) { values.put(id,defaults.get(id)); }
        rows.add(()->numberField(label,number(id),min,max,v->values.put(id,Integer.toString(v))));
        return this;
    }
    public boolean enabled(String id) { return Boolean.parseBoolean(values.get(id)); }
    public int number(String id) { return Integer.parseInt(values.get(id)); }
    public void reset() { values.clear(); values.putAll(defaults); }
    public Box panel() { return new Box(false,rows.stream().map(Supplier::get).toList()); }
}
