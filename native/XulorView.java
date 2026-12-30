import java.util.function.Consumer;
import sdk.UI;
import sdk.Extensions.*;

final class XulorView implements Mounts.Bridge<fQs> {
    static volatile boolean ready;
    private final ShortcutBar extra=new ShortcutBar();
    private final Mounts<fQs> overflow=new Mounts<>(this);
    private final Attachments<fQs> changes=new Attachments<>(new Attachments.Host<>() {
        public fQs find(Target key) {
            fQs root=XulorView.this.find(key.dialog());
            if (root==null || root.getElementMap()==null) return null;
            return root.getElementMap().wr(key.element());
        }
        public Runnable attach(fQs target,Insert spec,Consumer<Runnable> dispatch) {
            if (!(target instanceof fJG parent) || !(parent.getLayoutManager() instanceof gaP))
                throw new IllegalArgumentException("Expected a fixed Xulor container "+spec.target());
            if (parent.getWidth()<1 || parent.getHeight()<1) return null;
            var occupied=new java.util.ArrayList<java.awt.Rectangle>();
            collect(parent,parent,occupied);
            var place=Attachments.place(spec,parent.getWidth(),parent.getHeight(),occupied);
            if (place==null && spec.target().equals(sdk.Extensions.SIDEBAR))
                return extra.add(spec.button(),dispatch);
            if (place==null) throw new IllegalStateException("Aucune place libre pour "+spec.button().id());
            return NativeDialog.insert(parent,place,dispatch);
        }
        private void collect(fJG root,fJG group,java.util.List<java.awt.Rectangle> occupied) {
            if (group.getWidgetChildren()==null) return;
            for (fNk w:group.getWidgetChildren()) {
                if (!w.getVisible()) continue;
                if (w instanceof fJn || w instanceof fMm || w instanceof fJN) {
                    int x=w.getX(root), y=root.getHeight()-w.getY(root)-w.getHeight();
                    if (w.getWidth()>0 && w.getHeight()>0)
                        occupied.add(new java.awt.Rectangle(x,y,w.getWidth(),w.getHeight()));
                } else if (w instanceof fJG nested) collect(root,nested,occupied);
            }
        }
        public String read(fQs target) {
            if (target instanceof fJn b) return b.getText();
            if (target instanceof fKf label) return label.getText();
            throw new IllegalArgumentException("Expected a label or button");
        }
        public void write(fQs target,String text) {
            if (target instanceof fJn b) b.setText(text);
            else ((fKf)target).setText(text);
        }
    });
    public void extensions(String owner,java.util.List<Change> next,Consumer<Runnable> dispatch) {
        changes.replace(owner,next,dispatch);
        refresh();
    }
    void refresh() {
        changes.refresh();
        try { extra.render(overflow); }
        catch (RuntimeException e) { Dev.log.println("[Xulor] toolbar "+e); }
    }
    public void animate(fQs root,Slide slide) {
        var w=(fNq)root;
        int x=w.getX(), y=w.getY();
        w.setPosition(x+slide.dx(),y+slide.dy());
        w.setUsePositionTween(true);
        w.setPosition(x,y,slide.millis());
    }
    public fQs find(String id) { return fHm.gEk().uN(id); }
    public fQs create(String id, UI.Window window, Consumer<Runnable> dispatch) {
        NativeDialog.active.set(new NativeDialog.Request(window, dispatch,id.replaceFirst("_[ab]$","")));
        try {
            var root = fHm.gEk().a(id, NativeDialog.class.getName(), 0L);
            if (!(root instanceof fNq)) throw new IllegalStateException("Cannot mount " + id);
            Dev.log.println("[Xulor] mounted " + id + " " + window.title());
            return root;
        } finally { NativeDialog.active.remove(); }
    }
    public void position(fQs current, fQs previous) {
        var next = (fNq) current;
        var prior = (fNq) previous;
        next.setX(prior.getX());
        next.setY(prior.getY());
    }
    public void dispose(String id) { fHm.gEk().M(id,true); }
}
