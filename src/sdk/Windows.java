package sdk;

import java.util.*;
import static sdk.UI.*;

/** Frame styles observed in the 1.94.3 inventory, options and market dialogs. */
public final class Windows {
    private Windows() {}
    public enum Template {
        INVENTORY("windowBackgroundSmallRepeated","windowHeaderSmall",48,14,6),
        SETTINGS("windowBackgroundRepeated","WindowHeaderMedium",56,18,8),
        DIALOG("windowBackgroundSecondary","WindowHeaderMediumSecondary",56,18,8);
        public final String background, header;
        public final int headerHeight, padding, gap;
        Template(String background,String header,int height,int padding,int gap) {
            this.background=background;
            this.header=header;
            this.headerHeight=height;
            this.padding=padding;
            this.gap=gap;
        }
    }

    /** Frame controls are outside the body to preserve click numbering in old mods. */
    public record Options(Template template, boolean movable, Runnable close, Runnable toggle, boolean folded, Extensions.Slide slide) {
        public Options(Template template,boolean movable,Runnable close,Runnable toggle,boolean folded) {
            this(template,movable,close,toggle,folded,null);
        }
        public Options { Objects.requireNonNull(template); }
        public Options(Template template) { this(template,true,null,null,false); }
        public Options folding(boolean value,Runnable callback) {
            return new Options(template,movable,close,callback,value,slide);
        }
    }
    public static Button primary(String text,Runnable action) { return button(text,action).styled("primaryMedium"); }
    public static Button secondary(String text,Runnable action) { return button(text,action).styled("secondaryMedium"); }
    public static Button danger(String text,Runnable action) { return button(text,action).styled("negativeMedium"); }
    public static Window confirmation(String title,String message,String action,Runnable accept,Runnable cancel) {
        return panel(title).template(Template.DIALOG).width(420).onClose(cancel).text(message)
            .actions(button("Annuler",cancel).styled("secondaryLarge").named("cancel"),
                     button(action,accept).styled("primaryLarge").named("accept")).build();
    }
    public static Panel panel(String title) { return new Panel(title); }
    public enum Size { SMALL, MEDIUM, LARGE }
    public static final class Panel {
        private final String title;
        private int x=80,y=120,width=380;
        private Template template=Template.INVENTORY;
        private final List<Widget> body=new ArrayList<>();
        private final List<Widget> footer=new ArrayList<>();
        private int maxHeight;
        private boolean stable;
        public Panel height(int height) { maxHeight(height); stable=true; return this; }
        public Panel maxHeight(int height) {
            if (height<160 || height>1100) throw new IllegalArgumentException("Window height");
            maxHeight=height; return this;
        }
        public Panel size(Size size) { return width(switch(size){case SMALL->360;case MEDIUM->560;case LARGE->760;}); }
        public Panel description(String text) { return add(label(text)); }
        public Panel status(String message,Status state) { footer.add(Components.statusBar(message,state)); return this; }
        public Panel closeButton(Runnable close) { return onClose(close).actions(secondary("Fermer",close).named("close")); }
        public <T> Panel list(List<T> values,java.util.function.Function<T,Widget> item) { return add(Components.listView(values,item)); }
        private final List<Button> actions=new ArrayList<>();
        private Runnable close;
        private boolean movable=true;
        private Extensions.Slide slide;
        public Panel slideIn(int dx,int dy,int millis) { slide=new Extensions.Slide(dx,dy,millis); return this; }
        private Panel(String title) { this.title=title; }
        public Panel at(int x,int y) { this.x=x;this.y=y;return this; }
        public Panel width(int width) { this.width=width;return this; }
        public Panel template(Template style) { template=style;return this; }
        public Panel movable(boolean value) { movable=value;return this; }
        public Panel onClose(Runnable action) { close=Objects.requireNonNull(action);return this; }
        public Panel add(Widget... widgets) { body.addAll(List.of(widgets));return this; }
        public Panel text(String text) { return add(label(text)); }
        public Panel section(String title,Widget... widgets) { return add(heading(title),column(widgets)); }
        public Panel actions(Button... buttons) { actions.addAll(List.of(buttons));return this; }
        public Panel grid(int columns,Widget... widgets) {
            if (columns<1) throw new IllegalArgumentException("Invalid grid");
            for (int i=0;i<widgets.length;i+=columns)
                add(row(Arrays.copyOfRange(widgets,i,i+Math.min(columns,widgets.length-i))));
            return this;
        }
        public Window build() {
            var content=new ArrayList<>(body);
            var bottom=new ArrayList<>(footer);
            if (!actions.isEmpty()) bottom.add(row(actions.toArray(Widget[]::new)));
            if (maxHeight>0) {
                int inner=width-2*template.padding;
                int available=maxHeight-template.headerHeight-template.padding-template.gap;
                for (Widget w:bottom) available-=template.gap+WindowLayout.measure(w,inner,template.gap).bounds().height();
                if (available<48 || inner<1) throw new IllegalArgumentException("Height too small for footer and header");
                var middle=new Box(false,body);
                int used=WindowLayout.measure(middle,inner,template.gap).bounds().height();
                if (used>available) {
                    content.clear();
                    content.add(new Scroll(available,middle));
                } else if (stable) {
                    content.clear();
                    content.add(middle.minHeight(available));
                }
            }
            content.addAll(bottom);
            return new Window(title,width,x,y,new Box(false,content),new Options(template,movable,close,null,false,slide));
        }
    }
}
