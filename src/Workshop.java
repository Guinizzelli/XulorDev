import java.nio.file.*;
import java.util.*;
import java.util.function.Consumer;
import javax.lang.model.SourceVersion;
import sdk.UI.*;

public final class Workshop implements Dev.View {
    record Preview(Window window, Consumer<Runnable> dispatch) {}
    final Map<String,Preview> windows = new TreeMap<>();
    private final Map<String,Map<String,Runnable>> shortcuts=new HashMap<>();
    public void extensions(String owner,List<sdk.Extensions.Change> changes,Consumer<Runnable> dispatch) {
        var actions=new TreeMap<String,Runnable>();
        for (var c:changes) if (c instanceof sdk.Extensions.Insert i && i.button().enabled())
            actions.put(i.button().id(),()->dispatch.accept(i.button().click()));
        if (actions.isEmpty()) shortcuts.remove(owner); else shortcuts.put(owner,actions);
    }

    public void show(String name, Window window, Consumer<Runnable> dispatch) {
        windows.put(name, new Preview(window, dispatch));
    }
    public void remove(String name) { windows.remove(name); }
    public boolean present(String name) { return windows.containsKey(name); }

    private static void create(Path dir, String id, String template) throws Exception {
        if (!id.matches("[A-Z][A-Za-z0-9_]*") || !SourceVersion.isName(id)
                || Set.of("Mod","Context","UI","Window","List","String","Integer","Button","Box","Label").contains(id))
            throw new IllegalArgumentException("Choose a class name such as MyMod");
        String source = """
            import sdk.Context;
            import sdk.Mod;
            import static sdk.UI.*;

            public class %s implements Mod {
                private Context ctx;

                public void open(Context context) { ctx = context; }

                public Window build() {
                    int n = ctx.number("score", 0);
                    return window("%s", 360, 410, 120,
                        numberField("Score", n, 0, 100, v -> ctx.put("score", v)),
                        button("Publish", () -> ctx.emit("score.changed", Integer.toString(n))),
                        button("Reset", n > 0, () -> ctx.forget("score")));
                }
            }
            """.formatted(id, id);
        Files.createDirectories(dir);
        Path file = dir.resolve(id + ".java");
        if (Files.exists(dir.resolve(id)) || Files.exists(file)) throw new FileAlreadyExistsException(id);
        if (!template.equals("simple")) {
            String sample = switch (template) {
                case "settings" -> "Preferences";
                case "journal" -> "Journal";
                case "native" -> "Panels";
                case "hud" -> "Shortcuts";
                case "project" -> null;
                default -> throw new IllegalArgumentException("Unknown template " + template);
            };
            if (sample != null) source = Projects.read(Path.of("examples",sample+".java"))
                .replace("public class "+sample+" ", "public class "+id+" ");
            Path root = Files.createDirectory(dir.resolve(id));
            Path src = Files.createDirectories(root.resolve("src/demo"));
            Files.writeString(src.resolve("Title.java"),"package demo; final class Title { static final String NAME = \""+id+"\"; }",StandardOpenOption.CREATE_NEW);
            source = "package demo;\n" + source.replaceFirst("window\\(\"[^\"]+\"", "window(Title.NAME");
            if (template.equals("native")) source=source.replace("panel(\"Talent Workshop\")","panel(Title.NAME)");
            Files.writeString(src.resolve(id+".java"), source, StandardOpenOption.CREATE_NEW);
            Files.writeString(root.resolve("mod.properties"), "id="+id+"\nmain=demo."+id+"\nversion=1.0.0\nsdk="+Projects.SDK+"\n", StandardOpenOption.CREATE_NEW);
            System.out.println(root);
            return;
        }
        Files.writeString(file, source, StandardOpenOption.CREATE_NEW);
        System.out.println(file);
    }

    private Tree tree(String name) {
        var entry=windows.get(name);
        if (entry==null) throw new IllegalArgumentException("Window not found "+name);
        return new Tree(entry.window);
    }
    private Tree preview(String name) {
        Tree result=tree(name);
        System.out.println(name+" | "+String.join("\n",result.lines));
        return result;
    }

    private void scenario(Path path,String initial,Dev dev) throws Exception {
        String target=initial;
        int line=0;
        for (String raw:Files.readAllLines(path)) {
            line++;
            if (raw.isBlank() || raw.stripLeading().startsWith("#")) continue;
            try {
                String[] pair=raw.stripLeading().split(" ",2);
                String arg=pair.length>1 ? pair[1] : "";
                switch(pair[0]) {
                    case "window" -> { tree(arg); target=arg; }
                    case "absent" -> { if (present(arg)) throw new IllegalStateException(arg); }
                    case "click" -> tree(target).click(arg,windows.get(target).dispatch);
                    case "extension" -> {
                        var action=shortcuts.getOrDefault(initial,Map.of()).get(arg);
                        if (action==null) throw new IllegalArgumentException("Extension not found "+arg);
                        action.run();
                    }
                    case "drag" -> {
                        String[] ids=arg.split("\\s+");
                        if (ids.length!=2) throw new IllegalArgumentException("drag source destination");
                        tree(target).drag(ids[0],ids[1],windows.get(target).dispatch);
                    }
                    case "set" -> {
                        String[] kv=arg.split("=",2);
                        tree(target).input(kv[0],kv[1],windows.get(target).dispatch);
                    }
                    case "event" -> {
                        String[] kv=arg.split("=",2);
                        dev.fixtureEvent(initial,kv[0],kv[1]);
                    }
                    case "expect", "await" -> {
                        long end=System.nanoTime()+3_000_000_000L;
                        while (true) {
                            drain();
                            if (String.join("\n",tree(target).lines).contains(arg)) break;
                            if (!pair[0].equals("await") || System.nanoTime()>=end) throw new IllegalStateException("Absent "+arg);
                            Thread.sleep(10);
                        }
                    }
                    default -> throw new IllegalArgumentException(raw);
                }
                drain();
                if (dev.errors()>0) throw new IllegalStateException("Mod error");
            } catch (Exception e) { throw new IllegalStateException(path+":"+line+" "+raw+" — "+e,e); }
        }
        System.out.println("PASS "+path);
    }
    final java.util.Queue<Runnable> jobs=new java.util.concurrent.ConcurrentLinkedQueue<>();
    void drain() {
        for (Runnable action;(action=jobs.poll())!=null;) action.run();
    }

    static void run(String... args) throws Exception {
        Path dir = Path.of(args[0]);
        String command = args[1];
        if (command.equals("doctor")) {
            if (Runtime.version().feature()<21 || javax.tools.ToolProvider.getSystemJavaCompiler()==null)
                throw new IllegalStateException("JDK 21 required");
            try { Class.forName("fHm",false,Workshop.class.getClassLoader()); throw new IllegalStateException("Client detected"); }
            catch (ClassNotFoundException expected) { System.out.println("OK JDK "+Runtime.version()+" SDK "+Projects.SDK+" offline"); }
            return;
        }
        if (command.equals("new")) { create(dir, args[2],args.length>3 ? args[3] : "simple"); return; }
        if (Set.of("enable","disable","reload").contains(command)) {
            String id = Projects.id(args[2]);
            if (!Files.isRegularFile(dir.resolve(id+".java")) && !Files.isRegularFile(dir.resolve(id+"/mod.properties")))
                throw new IllegalArgumentException("Project not found " + id);
            Path marker = dir.resolve(id + (command.equals("reload") ? ".reload" : ".disabled"));
            if (Files.isSymbolicLink(marker)) throw new IllegalArgumentException("Symbolic links are not allowed");
            if (command.equals("enable")) Files.deleteIfExists(marker);
            else Files.writeString(marker,UUID.randomUUID().toString(), LinkOption.NOFOLLOW_LINKS,
                StandardOpenOption.CREATE,StandardOpenOption.TRUNCATE_EXISTING,StandardOpenOption.WRITE);
            return;
        }
        if (command.equals("list") || command.equals("inspect")) {
            var scan = Projects.scan(dir);
            scan.sources().forEach((key,p) -> {
                if (command.equals("list") || key.equals(args[2]))
                    System.out.printf("%s %s | %s | %s%n", key,p.version(),p.main(),p.units().keySet());
            });
            try (var disabled = Files.newDirectoryStream(dir,"*.disabled")) {
                disabled.forEach(path -> System.out.println("Disabled " + path.getFileName()));
            }
            if (!scan.broken().isEmpty()) throw new IllegalStateException(scan.broken().toString());
            if (command.equals("inspect") && !scan.sources().containsKey(args[2]))
                throw new IllegalArgumentException("Active project not found " + args[2]);
            return;
        }
        Workshop workshop = new Workshop();
        Dev dev = new Dev(workshop,workshop.jobs::add);
        try {
            if (command.equals("watch")) {
                int seconds=Integer.parseInt(args[3]);
                if (seconds<1 || seconds>86400) throw new IllegalArgumentException("Duration must be between 1 and 86400 seconds");
                long end=System.nanoTime()+seconds*1_000_000_000L;
                Tree last=null;
                do {
                    dev.scan(dir);
                    workshop.drain();
                    if (workshop.present(args[2])) {
                        Tree current=workshop.tree(args[2]);
                        String diff=current.diff(last);
                        if (!diff.isBlank()) System.out.println(diff);
                        last=current;
                    } else if (last!=null) {
                        System.out.println("- "+args[2]);
                        last=null;
                    }
                    try { Thread.sleep(250); }
                    catch (InterruptedException stopped) { Thread.currentThread().interrupt(); break; }
                } while (System.nanoTime()<end && !Thread.currentThread().isInterrupted());
                if (last==null) throw new IllegalStateException("No valid version found");
                return;
            }
            String only = command.equals("check") && args.length>2 && !args[2].isBlank() ? args[2] : null;
            dev.scan(dir,only);
            dev.scan(dir,only);
            workshop.drain();
            if (dev.errors()!=0) throw new IllegalStateException("Validation failed");
            if (workshop.windows.isEmpty() && workshop.shortcuts.isEmpty()) throw new IllegalStateException("No active mods in "+dir);
            if (command.equals("check")) {
                System.out.println("OK "+workshop.windows.keySet());
                return;
            }
            String name=args[2];
            if (command.equals("scenario")) { workshop.scenario(Path.of(args[3]),name,dev); return; }
            String shortcut=System.getProperty("xulor.openShortcut","");
            if (!shortcut.isBlank()) {
                var open=workshop.shortcuts.getOrDefault(name,Map.of()).get(shortcut);
                if (open==null) throw new IllegalArgumentException("Shortcut not found "+shortcut);
                open.run();
                workshop.drain();
                if (dev.errors()>0) throw new IllegalStateException("Could not open window");
            }
            if (command.equals("export")) { workshop.tree(name).export(Path.of(args[3])); return; }
            Tree current=workshop.preview(name);
            for (int i=3;i<args.length;i++) {
                current.click(args[i],workshop.windows.get(name).dispatch);
                workshop.drain();
                if (dev.errors()!=0) throw new IllegalStateException("Click failed");
                current=workshop.preview(name);
            }
            if (args.length>3) for (String id:workshop.windows.keySet())
                if (!name.equals(id)) workshop.preview(id);
        } finally { dev.shutdown(); }
    }

    public static void main(String[] args) {
        try { run(args); }
        catch (Exception e) {
            System.err.println("Command failed " + args[1] + " — " + e);
            System.exit(1);
        }
    }
}
