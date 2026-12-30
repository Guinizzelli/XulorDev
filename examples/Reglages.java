import sdk.Context;
import sdk.Mod;
import static sdk.UI.*;
import java.util.List;

public class Reglages implements Mod {
    private Context ctx;
    public void open(Context ctx) { this.ctx = ctx; }

    public Window build() {
        int mode = ctx.number("mode", 0);
        boolean active = ctx.number("active", 1) == 1;
        return window("Réglages", 360, 420, 120,
            choice(List.of("Solo", "Groupe", "Duo"), mode, n -> ctx.put("mode", n)),
            toggle("Afficher les rappels", active, () -> ctx.put("active", active ? 0 : 1)),
            numberField("Tours", ctx.number("turns", 3), 1, 10, n -> ctx.put("turns", n)));
    }
}
