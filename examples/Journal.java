import sdk.Context;
import sdk.Mod;
import static sdk.UI.*;
import java.util.*;

public class Journal implements Mod {
    private final List<String> history = new ArrayList<>();
    private int page, tab;

    public void open(Context ctx) {
        ctx.on("score.changed", value -> {
            history.addFirst("Score reçu : " + value);
            if (history.size() > 50) history.removeLast();
            page = 0;
        });
    }

    public Window build() {
        return window("Journal", 350, 60, 120,
            tabs(List.of("Historique", "Résumé"), tab, i -> tab = i),
            tab == 0 ? page(history, page, 4, item -> label(item), i -> page = i)
                     : label("Messages conservés : " + history.size()),
            button("Vider", !history.isEmpty(), () -> { history.clear(); page = 0; }));
    }
}
