import java.util.List;
import sdk.Mod;
import static sdk.Extensions.*;
import static sdk.UI.*;
import static sdk.Windows.*;

public class Raccourcis implements Mod {
    private boolean open=true;
    private String left="Rubis", right="Saphir";
    private void swap(String source) {
        String tmp=left;
        left=right;
        right=tmp;
    }
    public boolean visible() { return open; }
    public List<Change> extensions() {
        return List.of(
            sidebar("gems","starHudMenuButton",()->open=!open),
            inventory(secondary("Mes gemmes",()->open=true).named("bagGems"))
        );
    }
    public Window build() {
        return panel("Mes gemmes").width(340).at(160,180)
            .slideIn(-32,0,180).onClose(()->open=false)
            .text("Glisse une gemme sur l’autre pour les échanger.")
            .grid(2,slot("left","gems",left,this::swap),slot("right","gems",right,this::swap))
            .actions(secondary("Fermer",()->open=false).named("hide"))
            .build();
    }
}
