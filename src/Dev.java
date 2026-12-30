import java.nio.file.*;
import java.util.*;
import java.util.function.Consumer;
import sdk.UI;
import sdk.Mod;
import sdk.Context;

public final class Dev {
    static java.io.PrintStream log = System.err;
    interface View {
        void show(String name, UI.Window window, Consumer<Runnable> dispatch);
        void remove(String name);
        boolean present(String name);
        default void extensions(String owner,List<sdk.Extensions.Change> changes,Consumer<Runnable> dispatch) {}
    }

    private static final class Session {
        final Mod mod;
        final Map<String,String> state;
        final Map<String,List<Consumer<String>>> handlers = new HashMap<>();
        long render;
        Context context;
        Map<String,UI.Window> windows = Map.of();
        Consumer<Runnable> dispatch;
        Session(Mod mod, Session prior) {
            this.mod = mod;
            state = prior == null ? new HashMap<>() : new HashMap<>(prior.state);
        }
    }
    private final Map<String, Session> live = new LinkedHashMap<>();
    private Session clicking;
    private final java.util.concurrent.atomic.AtomicInteger errors = new java.util.concurrent.atomic.AtomicInteger();
    int errors() { return errors.get(); }
    private void fail(String name, Throwable error) {
        errors.incrementAndGet();
        log.println("[Xulor] error in " + name);
        error.printStackTrace(log);
    }
    private final Map<String, Projects.Source> seen = new HashMap<>();
    private final Set<String> tracked = new HashSet<>();
    private Map<String, Projects.Source> previous = Map.of();
    private final Map<String,String> readErrors = new HashMap<>();
    private final java.util.concurrent.ConcurrentMap<String,Object> pending = new java.util.concurrent.ConcurrentHashMap<>();
    private volatile boolean stopped;
    int activeCount() { return live.size(); }
    int subscriptions() {
        return live.values().stream().flatMap(s -> s.handlers.values().stream()).mapToInt(List::size).sum();
    }
    int pendingCount() { return pending.size(); }
    int timerCount() { return live.values().stream().mapToInt(s -> s.context.pendingTasks()).sum(); }
    private final View view;
    private final Consumer<Runnable> queue;

    Dev(View view, Consumer<Runnable> queue) {
        this.view = view;
        this.queue = task -> queue.accept(() -> {
            synchronized (this) { if (!stopped) task.run(); }
        });
    }

    private void close(Session session) {
        if (session == null) return;
        if (session.context!=null) session.context.close();
        try { session.mod.close(); } catch (Throwable e) { fail(session.mod.getClass().getName(), e); }
    }

    private void emit(Session sender, String topic, String value) {
        if (clicking != sender) throw new IllegalStateException("emit is allowed only inside a button callback");
        clicking = null;
        try {
            live.forEach((name, session) -> {
                var listeners = session.handlers.get(topic);
                if (listeners == null || listeners.isEmpty()) return;
                for (var callback : List.copyOf(listeners)) {
                    try { callback.accept(value); } catch (Throwable e) { fail(name, e); }
                }
                if (session != sender) {
                    try { draw(name, session); } catch (Throwable e) { fail(name, e); }
                }
            });
        } finally { clicking = sender; }
    }

    void fixtureEvent(String name,String topic,String payload) {
        Session source=Objects.requireNonNull(live.get(name));
        clicking=source;
        try { emit(source,topic,payload); draw(name,source); }
        finally { clicking=null; }
    }

    private void draw(String name, Session mod) {
        long version = mod.render + 1;
        var frames = new LinkedHashMap<String,UI.Window>();
        UI.Window modal=mod.mod.modal();
        if (modal!=null) frames.put(name,modal);
        else {
            if (mod.mod.visible()) frames.put(name,Objects.requireNonNull(mod.mod.build(),"build returned null"));
            mod.mod.windows().forEach((id,w) -> frames.put(name+"."+Projects.id(id),Objects.requireNonNull(w)));
        }
        var changes=sdk.Extensions.checked(modal==null?mod.mod.extensions():List.of());
        frames.replaceAll((id,w) -> {
            if (modal!=null || w.frame().toggle()!=null) return w;
            String key=":frame:"+id;
            boolean folded="1".equals(mod.state.get(key));
            return w.framed(w.frame().folding(folded,()->mod.state.put(key,folded?"0":"1")));
        });
        Consumer<Runnable> dispatch = action -> queue.accept(() -> {
            if (live.get(name) != mod || version != mod.render) return;
            try {
                clicking = mod;
                try { action.run(); } finally { clicking = null; }
                draw(name, mod);
            } catch (Throwable e) { fail(name, e); }
        });
        Session last=live.get(name);
        var done=new ArrayList<String>();
        try {
            for (var entry : frames.entrySet()) {
                view.show(entry.getKey(),entry.getValue(),dispatch);
                done.add(entry.getKey());
            }
            if (last!=null) for (String id : last.windows.keySet()) if (!frames.containsKey(id)) {
                view.remove(id);
                done.add(id);
            }
            view.extensions(name,changes,dispatch);
        } catch (Throwable failure) {
            for (String id : done.reversed()) try {
                if (last!=null && last.windows.containsKey(id)) view.show(id,last.windows.get(id),last.dispatch);
                else view.remove(id);
            } catch (Throwable rollback) { failure.addSuppressed(rollback); }
            throw failure;
        }
        mod.windows=frames;
        mod.dispatch=dispatch;
        mod.render = version;
    }

    synchronized void shutdown() {
        stopped = true;
        pending.clear();
        for (String name : List.copyOf(live.keySet())) replace(name, null);
    }

    // At JVM exit there is no guarantee the renderer still exists.
    synchronized void exit() {
        stopped=true;
        pending.clear();
        live.values().forEach(this::close);
        live.clear();
    }

    synchronized void restoreMissing() {
        live.forEach((name, mod) -> {
            if (mod.windows.keySet().stream().anyMatch(id -> !view.present(id))) {
                try { draw(name, mod); }
                catch (Throwable e) { fail(name, e); }
            }
        });
    }

    private void replace(String name, Class<? extends Mod> type) {
        Session candidate = null;
        try {
            if (type == null) {
                Session old=live.remove(name);
                if (old!=null) {
                    try { view.extensions(name,List.of(),null); } catch (Throwable e) { fail(name,e); }
                    for (String id : old.windows.keySet()) {
                        try { view.remove(id); } catch (Throwable e) { fail(name,e); }
                    }
                    close(old);
                }
                Dev.log.println("[Xulor] removed " + name);
                return;
            }
            var next = new Session(type.getConstructor().newInstance(), live.get(name));
            candidate = next;
            next.context = new Context(name, next.state, next.handlers, (topic, value) -> emit(next, topic, value),
                action -> queue.accept(() -> {
                    if (live.get(name)!=next || stopped) return;
                    try { action.run(); draw(name,next); } catch (Throwable e) { fail(name,e); }
                }));
            next.mod.open(next.context);
            draw(name, candidate);
            close(live.put(name, candidate));
            Dev.log.println("[Xulor] loaded " + name);
        } catch (Throwable e) {
            close(candidate);
            fail(name, e);
        }
    }

    private void enqueue(String name, Class<? extends Mod> type) {
        Object ticket = new Object();
        pending.put(name,ticket);
        queue.accept(() -> {
            if (pending.remove(name,ticket) && !stopped) replace(name,type);
        });
    }

    // Two identical snapshots avoid compiling a half-written save.
    void scan(Path folder) throws Exception {
        scan(folder,null);
    }
    void scan(Path folder, String only) throws Exception {
        if (stopped) return;
        var scan = Projects.scan(folder);
        var snapshot = scan.sources();
        if (only != null) {
            snapshot.keySet().retainAll(Set.of(only));
            scan.broken().keySet().retainAll(Set.of(only));
            if (scan.broken().isEmpty() && snapshot.isEmpty()) throw new IllegalArgumentException("Projet introuvable " + only);
        }
        readErrors.keySet().retainAll(scan.broken().keySet());
        scan.broken().forEach((name,error) -> {
            if (!error.toString().equals(readErrors.put(name,error.toString()))) fail(name,error);
            if (seen.containsKey(name)) snapshot.put(name,seen.get(name));
        });
        for (String name : pending.keySet()) {
            if (!Objects.equals(snapshot.get(name), seen.get(name)) && pending.remove(name)!=null) {
                seen.remove(name);
                tracked.add(name);
            }
        }
        for (String name : new HashSet<>(tracked)) {
            if (!snapshot.containsKey(name) && !previous.containsKey(name)) {
                tracked.remove(name);
                seen.remove(name);
                enqueue(name,null);
            }
        }
        snapshot.forEach((name, source) -> {
            if (source.equals(seen.get(name)) || !source.equals(previous.get(name))) return;
            seen.put(name, source);
            tracked.add(name);
            try {
                var type = new ModCompiler().compile(source);
                enqueue(name,type);
            } catch (Throwable e) { fail(name, e); }
        });
        previous = snapshot;
    }
}
