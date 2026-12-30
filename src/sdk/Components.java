package sdk;

import java.text.Normalizer;
import java.time.Duration;
import java.util.*;
import java.util.function.*;
import static sdk.UI.*;
import static sdk.Windows.*;

/** Composable controls. Models belong to the instance of the mod, never to a global registry. */
public final class Components {
    private Components() {}
    public static final Picture COMPASS=new Picture("miscellaneous/compass.tga","Boussole",32,32);
    public static Button iconButton(String id,String style,String tip,Runnable click) {
        return button("",click).named(id).styled(style).tooltip(tip);
    }
    public static Button checkbox(String id,String title,boolean value,Consumer<Boolean> change) {
        return toggle(title,value,()->change.accept(!value)).named(id);
    }
    public static Label loading(String message) { return themed("wipGold16",message+"…").maxLines(2); }
    public static Label statusBar(String text,Status state) {
        String prefix=state==Status.ERROR?"⚠ ":state==Status.SUCCESS?"✓ ":"";
        return themed("wipLight14",prefix+text).fixedLines(2);
    }
    public static Box listItem(Picture icon,String title,String description,Button action) {
        var info=column(themed("wipGold16",title).maxLines(1),label(description).maxLines(2));
        var details=flex(1,112,info);
        if (action==null) return row(cell(icon.width(),icon),details);
        int width=Math.clamp(Typography.buttonWidth(action.text()),90,230);
        return row(cell(icon.width(),icon),details,cell(width,action));
    }
    public static <T> Box listView(List<T> values,Function<T,Widget> render) {
        if (values.isEmpty()) return column(label("Aucun résultat"));
        List<Widget> rows=new ArrayList<>();
        for (T value:values) {
            Widget item=render.apply(value);
            Box box=item instanceof Box b?b:column(item);
            rows.add(box.style().isEmpty()?box.styled(rows.size()%2==0?"marketTableEvenCellColor":"marketTableOddCellColor"):box);
        }
        return new Box(false,rows);
    }
    public static final class Search {
        private String query="";
        private String needle="";
        public void set(String value) { query=value; needle=key(value.strip()); }
        private static String key(String text) {
            return Normalizer.normalize(text,Normalizer.Form.NFD).replaceAll("\\p{M}+","").toLowerCase(Locale.ROOT);
        }
        public Box bar(String id) {
            return row(new Input(id,query,96,this::set).action("Filtrer").liveSearch(),
                cell(38,button("",!query.isEmpty(),()->set("")).styled("crossTertiary").named(id+".clear").tooltip("Effacer la recherche")));
        }
        public <T> List<T> filter(List<T> values,Function<T,String> text) {
            return needle.isEmpty()?List.copyOf(values):values.stream().filter(t->key(text.apply(t)).contains(needle)).toList();
        }
    }
    public static final class Dropdown {
        private boolean expanded;
        public Box view(String id,List<String> labels,int selected,IntConsumer change) {
            var options=List.copyOf(labels);
            var rows=new ArrayList<Widget>();
            rows.add(secondary(options.get(selected)+(expanded?" ▲":" ▼"),()->expanded=!expanded).named(id));
            if (expanded) for (int i=0;i<options.size();i++) {
                int n=i;
                rows.add(button(options.get(i),n!=selected,()->{ expanded=false; change.accept(n); }).named(id+"."+n));
            }
            return new Box(false,rows);
        }
    }
    public static final class Toast {
        private String message="";
        private long revision;
        public void show(Context ctx,String text,Duration duration) {
            long token=++revision;
            message=text;
            ctx.after(duration,()->{ if (revision==token) message=""; });
        }
        public Widget view() { return message.isEmpty()?spacer(0,0):themed("wipGold16",message).maxLines(2); }
    }
    public record Column<T>(String title,Function<T,String> text,Comparator<T> order) {
        public Column(String title,Function<T,String> text) { this(title,text,Comparator.comparing(text,String.CASE_INSENSITIVE_ORDER)); }
    }
    public static final class DataTable<T> {
        private final List<Column<T>> columns;
        private int sort;
        private boolean reverse;
        public DataTable(List<Column<T>> columns) {
            this.columns=List.copyOf(columns);
            if (columns.isEmpty()) throw new IllegalArgumentException("Empty table");
        }
        public Box view(String id,List<T> values) {
            var headers=new ArrayList<Widget>();
            for (int i=0;i<columns.size();i++) {
                int n=i;
                String name=columns.get(i).title()+(i==sort?(reverse?" ↓":" ↑"):"");
                headers.add(flex(1,80,secondary(name,()->{ reverse=sort==n && !reverse; sort=n; }).named(id+"."+i)));
            }
            var order=columns.get(sort).order();
            var items=values.stream().sorted(reverse?order.reversed():order).toList();
            return column(new Box(true,headers),listView(items,item->row(columns.stream()
                .map(c->flex(1,80,label(c.text().apply(item)).maxLines(2))).toArray(Widget[]::new))));
        }
    }
}
