import java.util.*;
import java.util.function.Consumer;
import sdk.UI;
import sdk.Windows;
import static sdk.UI.*;

/** Owns only the secondary toolbar. The original dispatch still checks the mod generation. */
final class ShortcutBar {
    private final Map<Object,Button> shortcuts=new LinkedHashMap<>();
    private boolean dirty;
    private static final String NAME="__overflow";
    Runnable add(Button button,Consumer<Runnable> dispatch) {
        Object token=new Object();
        String tip=button.tooltip().isBlank()?button.id():button.tooltip();
        shortcuts.put(token,new Button(button.text(),()->dispatch.accept(button.click()),button.enabled(),"",button.style(),button.align(),tip));
        dirty=true;
        return ()->{ if (shortcuts.remove(token)!=null) dirty=true; };
    }
    void render(Dev.View view) {
        if (!dirty && (shortcuts.isEmpty() || view.present(NAME))) return;
        if (shortcuts.isEmpty()) view.remove(NAME);
        else {
            var icons=shortcuts.values().stream().map(b->cell(38,b)).toArray(Widget[]::new);
            var panel=Windows.panel("Mods").width(176).at(112,100).maxHeight(340).grid(3,icons).build();
            view.show(NAME,panel,Runnable::run);
        }
        dirty=false;
    }
}
