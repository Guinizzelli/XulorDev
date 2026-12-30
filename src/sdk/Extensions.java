package sdk;

import java.util.*;
import sdk.UI.Button;

/** A mod declares changes each render. Only the UI bridge holds native references. */
public final class Extensions {
    private Extensions() {}
    public sealed interface Change permits Insert,Caption {}
    public record Target(String dialog,String element) {
        public Target {
            if (!dialog.matches("[a-zA-Z][\\w.-]*") || !element.matches("[a-zA-Z][\\w.-]*"))
                throw new IllegalArgumentException("Invalid Xulor target");
        }
    }
    public static final Target SIDEBAR=new Target("worldAndFightBarDialog","hudButtonsContainer");
    public static final Target INVENTORY=new Target("inventoryDialog","equipInventWindow");
    public record Insert(Target target,Button button,int left,int top,int width,int height) implements Change {
        public Insert {
            Objects.requireNonNull(target);
            if (button.id().isEmpty() || left<0 || top<0 || width<1 || height<1 || width>1600 || height>1600)
                throw new IllegalArgumentException("Named button and valid bounds required");
        }
        public Insert at(int x,int y) { return new Insert(target,button,x,y,width,height); }
        public Insert tooltip(String text) { return new Insert(target,button.tooltip(text),left,top,width,height); }
        public boolean fits(int w,int h) { return left<=w-width && top<=h-height; }
    }
    public record Caption(Target target,String text) implements Change {
        public Caption { Objects.requireNonNull(target); Objects.requireNonNull(text); }
    }
    public static Insert sidebar(String id,String style,Runnable click) {
        return new Insert(SIDEBAR,UI.button("",click).named(id).styled(style),54,264,36,36);
    }
    public static Insert inventory(Button button) {
        return new Insert(INVENTORY,button,12,52,120,38);
    }
    public static List<Change> checked(List<Change> changes) {
        var ids=new HashSet<String>();
        var captions=new HashSet<Target>();
        for (Change c:changes) {
            if (c instanceof Insert i && !ids.add(i.button.id())) throw new IllegalArgumentException("Duplicate "+i.button.id());
            if (c instanceof Caption t && !captions.add(t.target)) throw new IllegalArgumentException("Duplicate "+t.target);
        }
        return List.copyOf(changes);
    }
    public record Slide(int dx,int dy,int millis) {
        public Slide {
            if (millis<1 || millis>3000 || Math.abs((long)dx)>1600 || Math.abs((long)dy)>1600)
                throw new IllegalArgumentException("Invalid slide");
        }
    }
}
