import java.util.*;
import java.util.function.Consumer;
import sdk.Extensions.*;

/** Re-resolve native targets after a dialog is closed, recreated or resized. */
final class Attachments<T> {
    // A closest free rectangle touches an obstacle edge, a boundary or the requested axis.
    static Insert place(Insert spec,int width,int height,List<java.awt.Rectangle> occupied) {
        if (!spec.fits(width,height)) return null;
        int w=spec.width(), h=spec.height();
        var xs=new TreeSet<>(List.of(0,spec.left(),width-w));
        var ys=new TreeSet<>(List.of(0,spec.top(),height-h));
        for (var r:occupied) {
            xs.add(r.x-w); xs.add(r.x+r.width);
            ys.add(r.y-h); ys.add(r.y+r.height);
        }
        Insert best=null;
        long distance=Long.MAX_VALUE;
        for (int x:xs) if (x>=0 && x<=width-w) for (int y:ys) if (y>=0 && y<=height-h) {
            long dx=x-spec.left(), dy=y-spec.top(), d=dx*dx+dy*dy;
            if (d>=distance) continue;
            boolean free=true;
            for (var r:occupied) if (r.intersects(x,y,w,h)) { free=false; break; }
            if (free) { best=spec.at(x,y); distance=d; }
        }
        return best;
    }
    interface Host<T> {
        T find(Target target);
        Runnable attach(T target,Insert spec,Consumer<Runnable> dispatch);
        String read(T target);
        void write(T target,String text);
    }
    private final Host<T> host;
    private final Map<String,List<Entry>> owners=new LinkedHashMap<>();
    private final Set<T> edited=Collections.newSetFromMap(new IdentityHashMap<>());
    Attachments(Host<T> host) { this.host=host; }
    private final class Entry {
        final Change spec;
        final Consumer<Runnable> dispatch;
        T current;
        Runnable undo;
        boolean warned;
        Entry(Change spec,Consumer<Runnable> dispatch) { this.spec=spec; this.dispatch=dispatch; }
        void clear() {
            Runnable cleanup=undo;
            undo=null; current=null;
            if (cleanup!=null) try { cleanup.run(); } catch (RuntimeException e) { Dev.log.println("[Xulor] detach "+e); }
        }
        void sync() {
            Target key=spec instanceof Insert i?i.target():((Caption)spec).target();
            T next=host.find(key);
            if (current==next) return;
            clear();
            if (next==null) return;
            if (spec instanceof Insert i) {
                undo=host.attach(next,i,dispatch);
                if (undo==null) return; // still waiting for layout
            } else {
                Caption caption=(Caption)spec;
                if (edited.contains(next)) return;
                String original=host.read(next);
                host.write(next,caption.text());
                edited.add(next);
                undo=()->{
                    edited.remove(next);
                    if (host.find(key)==next && caption.text().equals(host.read(next))) host.write(next,original);
                };
            }
            current=next;
        }
    }
    void replace(String owner,List<Change> changes,Consumer<Runnable> dispatch) {
        var old=owners.remove(owner);
        if (old!=null) old.forEach(Entry::clear);
        if (!changes.isEmpty()) owners.put(owner,changes.stream().map(c->new Entry(c,dispatch)).toList());
    }
    void refresh() {
        for (var group:owners.values()) for (Entry entry:group) {
            try { entry.sync(); }
            catch (RuntimeException e) {
                if (!entry.warned) Dev.log.println("[Xulor] extension "+entry.spec+" "+e);
                entry.warned=true;
            }
        }
    }
}
