import java.util.*;
import java.util.function.Consumer;
import sdk.UI;

/** Mount only on the UI queue. A reused identifier never implies ownership. */
final class Mounts<T> implements Dev.View {
    interface Bridge<T> {
        T find(String id);
        T create(String id, UI.Window window, Consumer<Runnable> dispatch);
        void position(T current, T previous);
        void dispose(String id);
        default void extensions(String owner,List<sdk.Extensions.Change> changes,Consumer<Runnable> dispatch) {}
        default void animate(T root,sdk.Extensions.Slide slide) {}
    }
    private record Entry<T>(String id, T root) {}
    private final Map<String,Entry<T>> owned = new HashMap<>();
    private final Bridge<T> bridge;
    Mounts(Bridge<T> bridge) { this.bridge = bridge; }
    public void extensions(String owner,List<sdk.Extensions.Change> changes,Consumer<Runnable> dispatch) {
        bridge.extensions(owner,changes,dispatch);
    }

    public boolean present(String name) {
        Entry<T> entry = owned.get(name);
        return entry != null && bridge.find(entry.id) == entry.root;
    }

    public void show(String name, UI.Window window, Consumer<Runnable> dispatch) {
        Entry<T> old = owned.get(name);
        String id = "xulorDev_" + name + (old != null && old.id.endsWith("_a") ? "_b" : "_a");
        if (bridge.find(id) != null) throw new IllegalStateException("Occupied " + id);
        try {
            T next = bridge.create(id, window, dispatch);
            if (next == null || bridge.find(id) != next)
                throw new IllegalStateException("Cannot mount " + id);
            if (old==null && window.frame().slide()!=null) bridge.animate(next,window.frame().slide());
            if (old != null) {
                bridge.position(next, old.root);
                if (present(name)) bridge.dispose(old.id);
            }
            owned.put(name, new Entry<>(id, next));
        } catch (Throwable failure) {
            try { if (bridge.find(id) != null) bridge.dispose(id); }
            catch (Throwable cleanup) { failure.addSuppressed(cleanup); }
            throw failure;
        }
    }

    public void remove(String name) {
        if (present(name)) bridge.dispose(owned.get(name).id);
        owned.remove(name);
    }
}
