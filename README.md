# XulorDev

Build WAKFU mod interfaces in Java 21 and test them offline. The workshop compiles your source files, simulates user interactions, and exports an HTML preview with a JSON layout. The SDK has no external dependencies.

XulorDev is an independent community project unaffiliated with Ankama. The optional Xulor adapter targets client version 1.94.3. The game client, artwork, and launcher are excluded from this repository.

## Try a sample

Install JDK 21 and PowerShell 7. From the repository root, run the following commands to preview the talent panel and test its confirmation dialog.

```powershell
./mod.ps1 doctor
./mod.ps1 export Panels -Folder examples -File build/Panels
./mod.ps1 scenario Panels -Folder examples -File scenarios/panels.txt
```

Open `build/Panels.html` to see the panel. Inspect `build/Panels.json` for component coordinates, sizes, and full labels. The HTML preview approximates fonts, colors, and icons. Native rendering and mouse behavior still need in-game testing.

**Only run trusted code.** The workshop compiles and executes Java with your user permissions. Git ignores the working directories `mods/`, `data/`, and `build/`.

## Create a counter

Run `./mod.ps1 new Counter` and replace the contents of `mods/Counter.java` with the following code.

```java
import sdk.Mod;
import sdk.Context;
import static sdk.UI.*;
import static sdk.Windows.*;

public class Counter implements Mod {
    private Context ctx;

    public void open(Context context) { ctx = context; }

    public Window build() {
        int n = ctx.number("score", 0);
        return panel("Counter").width(360)
            .section("Progress", pair("Points", n))
            .actions(primary("Add", () -> ctx.put("score", n + 1)).named("add"),
                     secondary("Reset", () -> ctx.forget("score")).named("reset"))
            .build();
    }
}
```

Simulate two clicks and a reset, export a preview, then watch for edits for one minute. The workshop recompiles the mod when you save it. The context keeps the counter value across successful reloads within the same session.

```powershell
./mod.ps1 preview Counter -Clicks add,add,reset
./mod.ps1 export Counter -File build/Counter
./mod.ps1 watch Counter -Seconds 60
```

The workshop builds the Java API in `build/xulor-sdk.jar`. Use `./mod.ps1 help` to see the available commands.

## Examples

| Example | What it demonstrates |
| --- | --- |
| [Panels](examples/Panels.java) | Point allocation, window controls, and confirmation dialogs |
| [Showcase](examples/Showcase.java) | Sortable tables, selection menus, notifications, and modals |
| [Shortcuts](examples/Shortcuts.java) | Sidebar and inventory buttons, local drag and drop |
| [Gallery](examples/Gallery.java) | Navigation, forms, pagination, and optional French labels |
| [Journal](examples/Journal.java) | Events and history |
| [Preferences](examples/Preferences.java) | Toggles, choices, and numeric settings |

Start from a template with `./mod.ps1 new MyPanel -Template native`. Other templates include `simple`, `project`, `hud`, `journal`, and `settings`.

## Layout and components

- [Windows](src/sdk/Windows.java) provides frames, sections, grids, and actions. Use `.maxHeight(500)` to scroll when needed or `.height(500)` to keep the panel at a fixed height.
- [UI](src/sdk/UI.java) provides `row`, `column`, `cell`, and `flex`. Rows stack vertically when the available width falls below their minimum.
- [Components](src/sdk/Components.java) provides search, lists, tables, and notifications. Keep stateful controls in fields on your mod instance.
- [Typography](src/sdk/Typography.java) measures text using local fonts with a system fallback. Use `.maxLines(2)` to limit a label or `.fixedLines(2)` to reserve two lines.
- [Navigation](src/sdk/Navigation.java) defaults to English. Call `language("fr")` on a `Navigation.Texts` instance to use its French translations.

## Run the tests

```powershell
./verify.ps1
```

This compiles the examples, checks components and layout, runs five [scenarios](scenarios), and validates the exports. The [optional native adapter](native/README.md) compiles separately.
