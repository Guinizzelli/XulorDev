import java.util.Map;
import sdk.Mod;
import sdk.Windows;
import static sdk.UI.*;
import static sdk.Windows.*;

public class Panels implements Mod {
    private int points = 3;
    private boolean asking;

    public Window build() {
        return panel("Talent Workshop").width(360).at(80, 120)
            .template(Windows.Template.SETTINGS)
            .section("Allocation", pair("Points remaining", points), progress(3 - points, 3))
            .grid(2, button("Strength", points > 0, () -> points--).named("force"),
                     button("Vitality", points > 0, () -> points--).named("life"))
            .actions(danger("Reset", () -> asking=true).named("reset"))
            .build();
    }

    public Map<String, Window> windows() {
        if (!asking) return Map.of();
        return Map.of("reset", confirmation("Reset","Refund all spent points?",
            "Confirm", () -> { points=3; asking=false; }, () -> asking=false));
    }
}
