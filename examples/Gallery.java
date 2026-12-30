import sdk.*;
import java.util.*;
import static sdk.UI.*;

public class Gallery implements Mod {
    private Navigation nav;
    private final Navigation.Texts strings=new Navigation.Texts()
        .add("title","Galerie","Gallery").add("count.one","{0} élément","{0} item")
        .add("count.many","{0} éléments","{0} items");
    private Context context;
    private boolean compact,open=true,detail,english;
    private int page,selected;
    private String saved="Ada";
    private final Form form=new Form("alias","Ada",24,
        text->text.isBlank()?"Name required":"",value->saved=value);
    private final List<String> entries=List.of("Wood","Water","Clay","Sand","Wool","Feather","Iron","Copper");
    public void open(Context ctx) {
        context=ctx;
        nav=new Navigation(ctx,"gallery","home","stats","form","list","media");
        english=ctx.number("en",1)==1;
    }
    public Window build() {
        strings.language(english?"en":"fr");
        var style=compact ? Navigation.Style.COMPACT : Navigation.Style.NORMAL;
        Widget body = switch (nav.current()) {
            case "stats" -> column(section("Profile",open,()-> open=!open,stat("Level",15,"Demo"),
                    pair("Rank",2),progress(7,12)), new Scroll(130,column(
                    Arrays.stream(Status.values()).map(s -> notice(s,s.name(),()->{})).toArray(Widget[]::new))));
            case "form" -> column(label("Value "+saved),form.view());
            case "list" -> column(new Input("filter",nav.filter(),30,text->{nav.filter(text); page=0;}),
                    tabs(List.of("A-Z","Z-A"),nav.tab(2),n->{nav.select(n);page=0;}),
                    table(entries,s->s.toLowerCase(Locale.ROOT).contains(nav.filter().toLowerCase(Locale.ROOT)),
                        nav.tab(2)==0?Comparator.naturalOrder():Comparator.reverseOrder(),page,style.perPage(),
                        s->row(button(s,()->selected=entries.indexOf(s)).named("select."+entries.indexOf(s)),label("x "+s.length())),
                        i->page=i),label("Selected "+entries.get(selected)));
            case "media" -> column(new Hint("Help","Client artwork"),
                new Picture("miscellaneous/dialogChoiceType/5.tga","Dialog choice"));
            default -> column(stringsLabel(),button("Stats",()->nav.go("stats")).named("stats"),
                button("Form",()->nav.go("form")).named("form"),
                button("Table",()->nav.go("list")).named("list"),
                button("Media",()->nav.go("media")).named("media"));
        };
        return style.panel(strings.get("title"),100,100,body,nav.backButton("Back").named("back"),
            toggle("Compact",compact,()->compact=!compact).named("compact"),
            toggle("French labels",!english,()->{english=!english;context.put("en",english?1:0);}).named("language"),
            toggle("Details",detail,()->detail=!detail).named("details"));
    }
    private Label stringsLabel() { return label(strings.count("count",entries.size())); }
    public Map<String,Window> windows() {
        return detail?Map.of("detail", window("Summary",210,530,100,label(saved),
            button("Close",()->detail=false).named("close"))):Map.of();
    }
}
