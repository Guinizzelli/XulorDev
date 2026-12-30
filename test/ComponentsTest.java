import java.util.*;
import sdk.*;
import static sdk.UI.*;
import static sdk.Windows.*;
import static sdk.Components.*;

public class ComponentsTest {
    private static void ok(boolean b,String issue) { if (!b) throw new AssertionError(issue); }
    public static void main(String[] args) {
        ok(Typography.buttonWidth("WWW")>Typography.buttonWidth("iii"),"variable widths");
        ok(Typography.size(themed("wipGold16","A"))==16,"style");
        ok(Typography.wrap(label("Un voyage vers Brâkmar").maxLines(1),62).clipped(),"ellipsis");
        var narrow=Typography.wrap(label("😀Été ".repeat(100)).fixedLines(2),18);
        ok(narrow.text().endsWith("…") && !narrow.text().contains("�"),"unicode");
        ok(Typography.wrap(label("a\nb"),140).text().equals("a\nb"),"explicit newline");
        var search=new Search();
        search.set("  BRAK  ");
        ok(search.filter(List.of("Astrub","Brâkmar"),s->s).equals(List.of("Brâkmar")),"accents");
        var f=WindowLayout.measure(row(flex(2,60,label("A")),flex(1,60,label("B"))),308,8);
        ok(f.children().getFirst().bounds().width()==180,"weighted flex");
        for (String message:List.of("OK","Échec ".repeat(180))) {
            var w=panel("Titre").width(300).height(280).text("Courte ligne")
                .status(message,Status.ERROR).closeButton(()->{}).build();
            ok(WindowLayout.plan(w).height()==280,"fixed height");
            if (message.length()>50) ok(new Tree(w).html.toString().contains("…"),"tooltip");
        }
        var tall=panel("Liste").width(320).maxHeight(270).list(Collections.nCopies(24,"Astrub"),
            s->listItem(COMPASS,s,"Centre",button("Voyager",()->{}))).actions(primary("Fermer",()->{})).build();
        var plan=WindowLayout.plan(tall);
        for (int h=160;h<=190;h++) {
            var stable=panel("Test").height(h).add(column(label("A")).minHeight(90)).build();
            ok(WindowLayout.plan(stable).height()==h,"height "+h);
        }
        ok(plan.height()==270 && plan.body().children().getFirst().widget() instanceof Scroll,"automatic scrolling");
        int[] picked={0};
        var dd=new Dropdown();
        var labels=List.of("B","A");
        ((Button)dd.view("order",labels,0,i->picked[0]=i).children().getFirst()).click().run();
        ((Button)dd.view("order",labels,0,i->picked[0]=i).children().getLast()).click().run();
        ok(picked[0]==1,"dropdown");
        var table=new DataTable<String>(List.of(new Column<>("Nom",s->s)));
        var tree=new Tree(window("T",300,0,0,table.view("sort",labels)));
        ok(tree.lines.getLast().endsWith("B"),"ascending");
        tree.click("sort.0",Runnable::run);
        ok(new Tree(window("T",300,0,0,table.view("sort",labels))).lines.getLast().endsWith("A"),"descending");
        var overflow=new ShortcutBar();
        var work=new Workshop();
        var release=overflow.add(iconButton("star","starHudMenuButton","Favoris",()->picked[0]++),Runnable::run);
        overflow.render(work);
        var visible=work.windows.values().iterator().next();
        var shortcuts=new Tree(visible.window());
        shortcuts.click("1",visible.dispatch());
        ok(picked[0]==2 && shortcuts.html.toString().contains("Favoris"),"overflow action");
        work.windows.clear();
        overflow.render(work);
        ok(work.windows.size()==1,"recreate lost toolbar");
        release.run();
        overflow.render(work);
        ok(work.windows.isEmpty(),"detach last shortcut");
        System.out.println("PASS components, typography ("+Typography.family()+"), overflow");
    }
}
