import java.time.Duration;
import java.util.List;
import sdk.*;
import static sdk.UI.*;
import static sdk.Windows.*;
import static sdk.Components.*;

public class Vitrine implements Mod {
    private final Dropdown dropdown=new Dropdown();
    private final Toast toast=new Toast();
    private final DataTable<String> table=new DataTable<>(List.of(
        new Column<>("Nom",s->s),
        new Column<>("Longueur",s->Integer.toString(s.length()),java.util.Comparator.comparingInt(String::length))));
    private final List<String> gems=List.of("Rubis","Saphir","Émeraude");
    private Context context;
    private int tab,choice;
    private boolean favorite,asking;
    public void open(Context ctx) { context=ctx; }
    public Window build() {
        var p=panel("Collection").size(Size.SMALL).maxHeight(500)
            .add(tabs(List.of("Choix","Tableau"),tab,n->tab=n));
        if (tab==0) p.add(dropdown.view("gem",gems,choice,n->choice=n),
            checkbox("pin","Favori",favorite,v->favorite=v),
            label("Sélection "+gems.get(choice)),toast.view());
        else p.add(table.view("sort",gems));
        return p.actions(secondary("Réinitialiser",()->asking=true).named("reset")).build();
    }
    public Window modal() {
        if (!asking) return null;
        return confirmation("Collection","Réinitialiser la sélection ?","Valider",()->{
            choice=tab=0;
            favorite=asking=false;
            toast.show(context,"Sélection réinitialisée",Duration.ofSeconds(3));
        },()->asking=false);
    }
}
