import sdk.Context;
import sdk.Mod;
import static sdk.UI.*;
import java.util.*;

public class Journal implements Mod {
    private final List<String> history = new ArrayList<>();
    private int page, tab;

    public void open(Context ctx) {
        ctx.on("score.changed", value -> {
            history.addFirst("Received score " + value);
            if (history.size() > 50) history.removeLast();
            page = 0;
        });
    }

    public Window build() {
        return window("Journal", 350, 60, 120,
            tabs(List.of("History", "Summary"), tab, i -> tab = i),
            tab == 0 ? page(history, page, 4, item -> label(item), i -> page = i)
                     : label("Saved messages " + history.size()),
            button("Clear", !history.isEmpty(), () -> { history.clear(); page = 0; }));
    }
}
