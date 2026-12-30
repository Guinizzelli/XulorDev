import sdk.WindowLayout;
import sdk.WindowLayout.*;
import java.util.*;
import sdk.UI.*;
import java.util.function.Consumer;
import java.nio.file.*;
import java.io.IOException;

/** One traversal defines CLI numbering, typed controls and both offline exports. */
final class Tree {
    final List<Button> actions = new ArrayList<>();
    final Map<String,Input> fields = new LinkedHashMap<>();
    final Map<String,Slot> slots = new LinkedHashMap<>();
    void drag(String source,String target,Consumer<Runnable> dispatch) {
        Slot end=slots.get(target);
        if (end==null) throw new IllegalArgumentException("Slot absent "+target);
        dispatch.accept(end.transfer(slots.get(source)));
    }
    final List<String> lines = new ArrayList<>();
    final StringBuilder html = new StringBuilder();
    final String json;

    Tree(Window window) {
        lines.add(window.title());
        var plan=WindowLayout.plan(window);
        var frame=window.frame();
        String body=frame.folded()?"null":node(window.body(),"  ");
        if (frame.toggle()!=null) control("frame.toggle",frame.folded()?"Développer":"Réduire",frame.toggle());
        if (frame.close()!=null) control("frame.close","Fermer",frame.close());
        json="{\"title\":"+quote(window.title())+",\"width\":"+window.width()+",\"height\":"+plan.height()
            +",\"x\":"+window.x()+",\"y\":"+window.y()+",\"template\":"+quote(frame.template().name())
            +",\"movable\":"+frame.movable()+",\"folded\":"+frame.folded()+",\"closable\":"+(frame.close()!=null)
            +",\"layout\":{\"header\":"+rect(plan.header())+",\"title\":"+rect(plan.title())
            +",\"toggle\":"+rect(plan.toggle())+",\"close\":"+rect(plan.close())
            +",\"body\":"+geometry(plan.body())+"},\"body\":"+body+"}";
        html.append("""
            <!doctype html><meta charset=utf-8><meta http-equiv="Content-Security-Policy" content="default-src 'none'; style-src 'unsafe-inline'">
            <title>Atelier XulorDev</title><style>
            *{box-sizing:border-box}body{background:#121c22;color:#e9e9da;font:14px/1.3 system-ui;padding:32px}
            main{position:relative;background:#212d36;border-radius:8px;outline:1px solid #62757b;box-shadow:0 12px 30px #0005}
            .part{position:absolute;overflow:hidden;overflow-wrap:anywhere;display:flex;align-items:center}
            .header{background:#314350;border-bottom:1px solid #566e73;border-radius:8px 8px 0 0}
            .title,.action,.primary,.danger{justify-content:center;text-align:center}
            .title{font:700 19px Georgia;color:#fff4d8}.heading{font-weight:bold;font-size:16px;color:#fae3b2}
            .action,.primary,.danger,.field{border-radius:5px;border:1px solid #728589;background:#3a525c;font-weight:600}
            .primary{background:#44754f;border-color:#76a172}.danger{background:#893f3d;border-color:#be7470}
            .dim{opacity:.55}.field{background:#192229;padding:0 6px}.scroll{overflow:auto;display:block}
            .even{background:#ffffff09}.odd{background:#00000018}.symbol{justify-content:center;color:#e5c181;font-size:23px}
            aside{margin:22px 0;color:#a6bbc0;font-size:12px}
            </style>
            """);
        html.append("<main style='width:").append(plan.width()).append("px;height:").append(plan.height()).append("px'>");
        part(plan.header(),"header","");
        caption(plan.title(),"title",WindowLayout.titleText(window.title(),plan.title().width()),window.title(),19);
        if (plan.toggle()!=null) part(plan.toggle(),"action",frame.folded()?"+":"−");
        if (plan.close()!=null) part(plan.close(),"action","×");
        if (plan.body()!=null) render(plan.body());
        html.append("</main><aside>Approximation statique · ").append(frame.template()).append(" · ")
            .append(plan.width()).append(" × ").append(plan.height()).append(" · ").append(frame.template().header).append("</aside>");
    }
    private static String rect(Rect r) {
        return r==null?"null":"{\"x\":"+r.x()+",\"y\":"+r.y()+",\"width\":"+r.width()+",\"height\":"+r.height()+"}";
    }
    private static String geometry(Node n) {
        if (n==null) return "null";
        var children=new StringJoiner(",","[","]");
        for (Node child:n.children()) children.add(geometry(child));
        return "{\"type\":"+quote(n.widget().getClass().getSimpleName())+",\"bounds\":"+rect(n.bounds())
            +",\"children\":"+children+"}";
    }
    private void control(String id,String text,Runnable action) {
        actions.add(new Button(text,action).named(id));
        lines.add("  #"+id+" "+text);
    }
    private void start(Rect r,String kind) {
        html.append("<div class='part ").append(kind).append("' style='left:").append(r.x()).append("px;top:")
            .append(r.y()).append("px;width:").append(r.width()).append("px;height:").append(r.height()).append("px'>");
    }
    private void part(Rect r,String kind,String text) {
        start(r,kind);
        html.append(escape(text)).append("</div>");
    }
    private void caption(Rect r,String kind,String display,String full,int size) {
        start(r,kind);
        html.append("<span style='white-space:pre-wrap;font-size:").append(size).append("px' title='")
            .append(escape(full)).append("'>").append(escape(display)).append("</span></div>");
    }
    private void render(Node item) {
        var w=item.widget();
        var r=item.bounds();
        if (!item.children().isEmpty()) {
            String skin=w instanceof Box box?box.style():"";
            start(r,w instanceof Scroll?"scroll":skin.equals("marketTableEvenCellColor")?"even":skin.equals("marketTableOddCellColor")?"odd":"");
            item.children().forEach(this::render);
            html.append("</div>");
        } else if (w instanceof Slot s) part(r,"action","↔ "+s.text());
        else if (w instanceof Button b) {
            String kind=b.style().startsWith("primary")?"primary":b.style().startsWith("negative")?"danger":"action";
            caption(r,kind+(b.enabled()?"":" dim"),b.text().isEmpty()?"◆":WindowLayout.buttonText(b.text(),r.width()),
                b.tooltip().isBlank()?b.text():b.tooltip(),14);
        } else if (w instanceof Label l) caption(r,sdk.UI.TITLE_STYLE.equals(l.style()) || "wipGold16".equals(l.style())?"heading":"",
                sdk.Typography.wrap(l,r.width()).text(),l.text(),sdk.Typography.size(l));
        else if (w instanceof Input input) part(r,"field",input.value());
        else if (w instanceof Hint hint) part(r,"",hint.title()+" ⓘ "+hint.help());
        else if (w instanceof Picture picture) caption(r,"symbol",picture.path().endsWith("compass.tga")?"✥":"◇",picture.alt(),24);
    }
    static String escape(String text) {
        return text.replace("&","&amp;").replace("<","&lt;").replace(">","&gt;").replace("\"","&quot;").replace("'","&#39;");
    }
    static String quote(String text) {
        StringBuilder s=new StringBuilder("\"");
        for (char c : text.toCharArray()) {
            if (c<32 || c=='"' || c=='\\' || Character.isSurrogate(c)) s.append(String.format("\\u%04x",(int)c));
            else s.append(c);
        }
        return s.append('"').toString();
    }
    private String node(Widget w,String indent) {
        String head="{\"type\":"+quote(w.getClass().getSimpleName());
        if (w instanceof Flex f) return head+",\"weight\":"+f.weight()+",\"minimum\":"+f.minimum()+",\"child\":"+node(f.child(),indent)+"}";
        if (w instanceof Sized sized) return head+",\"width\":"+sized.width()+",\"child\":"+node(sized.child(),indent)+"}";
        if (w instanceof Spacer sp) { return head+",\"width\":"+sp.width()+",\"height\":"+sp.height()+"}"; }
        if (w instanceof Box box) {
            lines.add(indent+(box.horizontal()?"Ligne":"Colonne"));
            var items=new StringJoiner(",");
            for (Widget child : box.children()) items.add(node(child,indent+"  "));
            return head+",\"horizontal\":"+box.horizontal()+",\"children\":["+items+"]}";
        }
        if (w instanceof Scroll scroll) {
            lines.add(indent+"Défilement "+scroll.height());
            var child=node(scroll.content(),indent+"  ");
            return head+",\"height\":"+scroll.height()+",\"content\":"+child+"}";
        }
        if (w instanceof Button b) {
            actions.add(b);
            lines.add(indent+"["+actions.size()+"] "+b.text()+(b.id().isEmpty()?"":" #"+b.id())+(b.enabled()?"":" (inactif)"));
            return head+",\"id\":"+quote(b.id())+",\"text\":"+quote(b.text())+",\"enabled\":"+b.enabled()+"}";
        }
        if (w instanceof Slot s) {
            slots.put(s.id(),s);
            lines.add(indent+"#"+s.id()+" ↔ "+s.text());
            return head+",\"id\":"+quote(s.id())+",\"group\":"+quote(s.group())+",\"text\":"+quote(s.text())+"}";
        }
        if (w instanceof Input input) {
            fields.put(input.id(),input);
            lines.add(indent+"#"+input.id()+" = "+input.value());
            return head+",\"id\":"+quote(input.id())+",\"value\":"+quote(input.value())+",\"limit\":"+input.limit()+"}";
        }
        String text=switch(w) {
            case Hint hint -> hint.title()+" · "+hint.help();
            case Picture pic -> "[Image] "+pic.alt()+" ("+pic.path()+")";
            case Label l -> l.text();
            default -> throw new IllegalStateException();
        };
        lines.add(indent+text);
        return head+",\"text\":"+quote(text)+"}";
    }
    void export(Path base) throws IOException {
        Files.createDirectories(base.toAbsolutePath().getParent());
        Files.writeString(Path.of(base+".html"),html);
        Files.writeString(Path.of(base+".json"),json);
    }
    Button button(String key) {
        if (key.matches("[0-9]+")) {
            int n=Integer.parseInt(key);
            if (n>0 && n<=actions.size()) return actions.get(n-1);
        } else for (Button b:actions) if (b.id().equals(key)) return b;
        throw new IllegalArgumentException("Bouton absent "+key);
    }
    void click(String key,Consumer<Runnable> dispatch) {
        Button b=button(key);
        if (!b.enabled()) throw new IllegalStateException("Disabled button "+key);
        dispatch.accept(b.click());
    }
    void input(String id,String value,Consumer<Runnable> dispatch) {
        Input input=fields.get(id);
        if (input==null || value.length()>input.limit()) throw new IllegalArgumentException("Saisie invalide "+id);
        dispatch.accept(()->input.submit().accept(value));
    }
    String diff(Tree prior) {
        if (prior==null) return String.join("\n",lines);
        var changes=new StringJoiner("\n");
        for (int i=0;i<Math.max(prior.lines.size(),lines.size());i++) {
            String before=i<prior.lines.size()?prior.lines.get(i):null;
            String after=i<lines.size()?lines.get(i):null;
            if (Objects.equals(before,after)) continue;
            if (before!=null) changes.add("- "+before);
            if (after!=null) changes.add("+ "+after);
        }
        return changes.toString();
    }
}
