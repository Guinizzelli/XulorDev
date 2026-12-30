import java.util.Map;
import sdk.Mod;
import sdk.Windows;
import static sdk.UI.*;
import static sdk.Windows.*;

public class Panneaux implements Mod {
    private int points = 3;
    private boolean asking;

    public Window build() {
        return panel("Atelier de talents").width(360).at(80, 120)
            .template(Windows.Template.SETTINGS)
            .section("Répartition", pair("Points restants", points), progress(3 - points, 3))
            .grid(2, button("Force", points > 0, () -> points--).named("force"),
                     button("Vitalité", points > 0, () -> points--).named("life"))
            .actions(danger("Réinitialiser", () -> asking=true).named("reset"))
            .build();
    }

    public Map<String, Window> windows() {
        if (!asking) return Map.of();
        return Map.of("reset", confirmation("Réinitialiser","Récupérer les points utilisés ?",
            "Confirmer", () -> { points=3; asking=false; }, () -> asking=false));
    }
}
