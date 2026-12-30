import sdk.*;
import java.util.*;
import static sdk.UI.*;

public class Galerie implements Mod {
    private Navigation nav;
    private final Navigation.Texts strings=new Navigation.Texts()
        .add("title","Galerie","Gallery").add("count.one","{0} élément","{0} item")
        .add("count.many","{0} éléments","{0} items");
    private Context context;
    private boolean compact,open=true,detail,english;
    private int page,selected;
    private String saved="Ada";
    private final Form form=new Form("alias","Ada",24,
        text->text.isBlank()?"Nom requis":"",value->saved=value);
    private final List<String> entries=List.of("Bois","Eau","Argile","Sable","Laine","Plume","Fer","Cuivre");
    public void open(Context ctx) {
        context=ctx;
        nav=new Navigation(ctx,"gallery","home","stats","form","list","media");
        english=ctx.number("en",0)==1;
    }
    public Window build() {
        strings.language(english?"en":"fr");
        var style=compact ? Navigation.Style.COMPACT : Navigation.Style.NORMAL;
        Widget body = switch (nav.current()) {
            case "stats" -> column(section("Profil",open,()-> open=!open,stat("Niveau",15,"Démo"),
                    pair("Rang",2),progress(7,12)), new Scroll(130,column(
                    Arrays.stream(Status.values()).map(s -> notice(s,s.name(),()->{})).toArray(Widget[]::new))));
            case "form" -> column(label("Valeur "+saved),form.view());
            case "list" -> column(new Input("filter",nav.filter(),30,text->{nav.filter(text); page=0;}),
                    tabs(List.of("A-Z","Z-A"),nav.tab(2),n->{nav.select(n);page=0;}),
                    table(entries,s->s.toLowerCase(Locale.ROOT).contains(nav.filter().toLowerCase(Locale.ROOT)),
                        nav.tab(2)==0?Comparator.naturalOrder():Comparator.reverseOrder(),page,style.perPage(),
                        s->row(button(s,()->selected=entries.indexOf(s)).named("select."+entries.indexOf(s)),label("x "+s.length())),
                        i->page=i),label("Choix "+entries.get(selected)));
            case "media" -> column(new Hint("Aide","Illustration du client"),
                new Picture("miscellaneous/dialogChoiceType/5.tga","Choix de dialogue"));
            default -> column(stringsLabel(),button("Stats",()->nav.go("stats")).named("stats"),
                button("Formulaire",()->nav.go("form")).named("form"),
                button("Tableau",()->nav.go("list")).named("list"),
                button("Médias",()->nav.go("media")).named("media"));
        };
        return style.panel(strings.get("title"),100,100,body,nav.backButton("Retour").named("back"),
            toggle("Compact",compact,()->compact=!compact).named("compact"),
            toggle("EN",english,()->{english=!english;context.put("en",english?1:0);}).named("language"),
            toggle("Détail",detail,()->detail=!detail).named("details"));
    }
    private Label stringsLabel() { return label(strings.count("count",entries.size())); }
    public Map<String,Window> windows() {
        return detail?Map.of("detail", window("Résumé",210,530,100,label(saved),
            button("Fermer",()->detail=false).named("close"))):Map.of();
    }
}
