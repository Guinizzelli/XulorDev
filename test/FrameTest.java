import java.util.*;
import sdk.*;
import sdk.WindowLayout.*;
import static sdk.UI.*;
import static sdk.Windows.*;

public class FrameTest {
    static int checks;
    static void require(boolean valid,Object target) {
        if (!valid) throw new AssertionError(target);
        checks++;
    }
    static void contained(Rect r,int width,int height) {
        require(r.width()+r.x()<=width && r.bottom(height)>=0,r);
    }
    static void verify(Node node) {
        Rect bounds=node.bounds();
        for (Node a:node.children()) {
            Rect r=a.bounds();
            if (!(node.widget() instanceof Scroll)) contained(r,bounds.width(),bounds.height());
            for (Node b:node.children()) {
                if (a==b) continue;
                Rect q=b.bounds();
                require(r.x()+r.width()<=q.x() || q.x()+q.width()<=r.x() ||
                    r.y()+r.height()<=q.y() || q.y()+q.height()<=r.y(),List.of(r,q));
            }
            verify(a);
        }
    }
    static void frame(Window w) {
        Plan p=WindowLayout.plan(w);
        contained(p.title(),p.width(),p.header().height());
        if (p.close()!=null) contained(p.close(),p.width(),p.header().height());
        if (p.toggle()!=null) {
            contained(p.toggle(),p.width(),p.header().height());
            require(p.title().x()+p.title().width()<=p.toggle().x(),p);
        }
        if (p.body()==null) { require(p.height()==p.header().height(),p); return; }
        contained(p.body().bounds(),p.width(),p.height());
        require(p.body().bounds().y()>=p.header().height(),p);
        verify(p.body());
    }
    public static void main(String[] args) {
        Runnable noop=()->{};
        var field=new Input("query","Zaap",4,v->{}).styled("searchField").action("Rechercher");
        require(field.value().equals("Zaap") && field.style().equals("searchField") &&
            field.action().equals("Rechercher"),field);
        var entry=WindowLayout.measure(field,104,6);
        require(entry.children().getLast().bounds().y()>0 &&
            ((Input)entry.children().getFirst().widget()).value().equals("Zaap"),entry);
        verify(entry);
        for (var theme:Template.values()) for (int width=140;width<=1600;width+=5) {
            Window w=panel("Titre de test").width(width).template(theme).onClose(noop)
                .text("Un texte long ".repeat(5)).grid(2,primary("Oui",noop),secondary("Non",noop))
                .add(row(cell(90,label("A")),cell(64,label("B")),label("C")),
                     new Input("test","",50,v->{}),row(cell(8,spacer(8,40)),label("Nom"),cell(70,label("Niveau"))))
                .actions(danger("Supprimer",noop)).build();
            frame(w.framed(w.frame().folding(false,noop)));
            frame(w.framed(w.frame().folding(true,noop)));
        }
        var tp=window("Fenêtre de test",440,420,120,column(heading("Fenêtre de test longue"),
            label("Échec : Action indisponible"),button("Afficher la destination",noop)));
        var t=WindowLayout.plan(tp);
        require(t.body().bounds().width()==412,t);
        frame(tp);
        var dialog=confirmation("Confirmation","Continuer ?","Oui",noop,noop);
        var tree=new Tree(dialog);
        require(tree.json.contains("DIALOG") && tree.html.toString().contains("WindowHeaderMediumSecondary"),tree.json);
        require(tree.button("frame.close").click()==noop,dialog);
        System.out.println("PASS "+checks+" geometry and frame checks");
    }
}
