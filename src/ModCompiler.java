import java.net.URI;
import java.io.*;
import java.util.*;
import javax.tools.*;
import sdk.Mod;

final class ModCompiler extends ClassLoader {
    private final Map<String, ByteArrayOutputStream> code = new HashMap<>();

    @Override protected Class<?> findClass(String name) throws ClassNotFoundException {
        var bytes = code.remove(name);
        if (bytes == null) throw new ClassNotFoundException(name);
        byte[] data = bytes.toByteArray();
        return defineClass(name, data, 0, data.length);
    }

    Class<? extends Mod> compile(Projects.Source source) throws IOException, ClassNotFoundException {
        String name = source.main();
        var compiler = Objects.requireNonNull(ToolProvider.getSystemJavaCompiler(), "JDK 21 required");
        var inputs = new ArrayList<JavaFileObject>();
        source.units().forEach((file,text) -> inputs.add(
            new SimpleJavaFileObject(URI.create("mem:///" + file), JavaFileObject.Kind.SOURCE) {
                public CharSequence getCharContent(boolean ignore) { return text; }
            }));
        try (var files = new ForwardingJavaFileManager<>(compiler.getStandardFileManager(null, null, null)) {
            @Override public JavaFileObject getJavaFileForOutput(Location loc, String id, JavaFileObject.Kind kind, FileObject sibling) {
                return new SimpleJavaFileObject(URI.create("mem:///" + id + ".class"), kind) {
                    public OutputStream openOutputStream() {
                        var buffer = new ByteArrayOutputStream();
                        code.put(id, buffer);
                        return buffer;
                    }
                };
            }
        }) {
            var options = List.of("-proc:none", "--release", "21", "-classpath", System.getProperty("xulor.sdk"));
            var diagnostics = new StringWriter();
            if (!compiler.getTask(diagnostics, files, null, options, null, inputs).call())
                throw new IllegalArgumentException("Invalid source " + name + "\n" + diagnostics);
        }
        if (!code.containsKey(name))
            throw new IllegalArgumentException("Point d'entrée manquant " + name);
        var type = findClass(name);
        if (!Mod.class.isAssignableFrom(type) || !java.lang.reflect.Modifier.isPublic(type.getModifiers())
                || java.lang.reflect.Modifier.isAbstract(type.getModifiers()))
            throw new IllegalArgumentException("Expected public class " + name + " implements Mod");
        return type.asSubclass(Mod.class);
    }
}
