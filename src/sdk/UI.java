package sdk;

import java.util.*;
import java.util.function.*;

public final class UI {
    private UI() {}
    public static final String TITLE_STYLE="windowTitle";
    public static final String BACKGROUND_STYLE="windowBackgroundRepeated";
    public static final int PANEL_PADDING=12, MIN_COLUMN=44, LABEL_HEIGHT=28, BUTTON_HEIGHT=32;
    public sealed interface Widget permits Label, Button, Box, Input, Picture, Scroll, Hint, Spacer, Sized, Slot, Flex {}
    public record Flex(int weight,int minimum,Widget child) implements Widget {
        public Flex {
            if (weight<1 || weight>100 || minimum<1 || minimum>2048) throw new IllegalArgumentException("Invalid flex");
            Objects.requireNonNull(child);
        }
    }
    public static Flex flex(int weight,int minimum,Widget child) { return new Flex(weight,minimum,child); }
    public record Slot(String id,String group,String text,Consumer<String> drop) implements Widget {
        public Slot { validId(id); validId(group); Objects.requireNonNull(text); Objects.requireNonNull(drop); }
        public boolean accepts(Slot source) { return source!=null && !id.equals(source.id) && group.equals(source.group); }
        public Runnable transfer(Slot source) {
            if (!accepts(source)) throw new IllegalArgumentException("Incompatible slots");
            return () -> drop.accept(source.id);
        }
    }
    public static Slot slot(String id,String group,String text,Consumer<String> drop) { return new Slot(id,group,text,drop); }
    public record Input(String id, String value, int limit, Consumer<String> submit, String style, String action,boolean live) implements Widget {
        public Input(String id,String value,int limit,Consumer<String> submit,String style,String action) { this(id,value,limit,submit,style,action,false); }
        public Input liveSearch() { return new Input(id,value,limit,submit,style,action,true); }
        public Input(String id, String value, int limit, Consumer<String> submit) { this(id,value,limit,submit,"","Valider"); }
        public Input {
            validId(id);
            if (limit<1 || limit>512 || value.length()>limit) throw new IllegalArgumentException("Invalid input length");
            Objects.requireNonNull(submit);
            style = style == null ? "" : style;
            action = action == null ? "" : action;
        }
        public Input styled(String nextStyle) { return new Input(id,value,limit,submit,nextStyle,action,live); }
        public Input action(String caption) { return new Input(id,value,limit,submit,style,caption,live); }
    }
    public record Picture(String path, String alt, int width, int height) implements Widget {
        public Picture(String path, String alt) { this(path,alt,64,64); }
        public Picture {
            if (!path.matches("[A-Za-z0-9_/-]+[.](png|tga)") || path.startsWith("/"))
                throw new IllegalArgumentException("Relative image path required");
            Objects.requireNonNull(alt);
            if (width<1 || height<1 || width>512 || height>512) throw new IllegalArgumentException("Invalid picture size");
        }
    }
    public record Scroll(int height, Box content) implements Widget {
        public Scroll {
            if (height<48 || height>1100) throw new IllegalArgumentException("Invalid scroll height");
            Objects.requireNonNull(content);
        }
    }
    public record Hint(String title, String help) implements Widget {
        public Hint { Objects.requireNonNull(title); Objects.requireNonNull(help); }
    }
    private static void validId(String id) {
        if (!id.matches("[A-Za-z][A-Za-z0-9_.-]*")) throw new IllegalArgumentException("Invalid action id "+id);
    }
    public record Label(String text, String style, String align,int lines,boolean reserve) implements Widget {
        public Label(String text,String style,String align) { this(text,style,align,10,false); }
        public Label maxLines(int n) { return new Label(text,style,align,n,false); }
        public Label fixedLines(int n) { return new Label(text,style,align,n,true); }
        public Label(String text, String style) { this(text,style,""); }
        public Label {
            Objects.requireNonNull(text); align = align == null ? "" : align;
            if (lines<1 || lines>100) throw new IllegalArgumentException("Invalid line count");
        }
    }
    public record Button(String text, Runnable click, boolean enabled, String id, String style, String align,String tooltip) implements Widget {
        public Button(String text, Runnable click, boolean enabled, String id, String style, String align) { this(text,click,enabled,id,style,align,""); }
        public Button tooltip(String tip) { return new Button(text,click,enabled,id,style,align,Objects.requireNonNull(tip)); }
        public Button(String text, Runnable click, boolean enabled, String id) { this(text,click,enabled,id,"",""); }
        public Button(String text, Runnable click, boolean enabled) { this(text,click,enabled,"","",""); }
        public Button(String text, Runnable click) { this(text, click, true, "", "", ""); }
        public Button {
            Objects.requireNonNull(text); Objects.requireNonNull(click); if (!id.isEmpty()) validId(id);
            style = style == null ? "" : style;
            align = align == null ? "" : align;
        }
        public Button named(String key) { return new Button(text,click,enabled,key,style,align,tooltip); }
        public Button styled(String value) { return new Button(text,click,enabled,id,value,align,tooltip); }
        public Button aligned(String value) { return new Button(text,click,enabled,id,style,value,tooltip); }
    }
    public record Box(boolean horizontal, List<Widget> children, String style,int minHeight) implements Widget {
        public Box(boolean horizontal,List<Widget> children,String style) { this(horizontal,children,style,1); }
        public Box(boolean horizontal, List<Widget> children) { this(horizontal,children,""); }
        public Box {
            children = List.copyOf(children); style = style == null ? "" : style;
            if (minHeight<1 || minHeight>2048) throw new IllegalArgumentException("Invalid minimum height");
        }
        public Box styled(String value) { return new Box(horizontal,children,value,minHeight); }
        public Box minHeight(int value) { return new Box(horizontal,children,style,value); }
    }
    public record Spacer(int width, int height) implements Widget {
        public Spacer {
            if (width<0 || height<0 || width>2048 || height>2048) throw new IllegalArgumentException("Invalid spacer");
        }
    }
    public record Sized(int width, Widget child) implements Widget {
        public Sized {
            if (width<1 || width>2048) throw new IllegalArgumentException("Invalid cell width");
            Objects.requireNonNull(child);
        }
    }
    public record Window(String title, int width, int x, int y, Box body, Windows.Options frame) {
        public Window(String title,int width,int x,int y,Box body) {
            this(title,width,x,y,body,new Windows.Options(Windows.Template.INVENTORY));
        }
        public Window framed(Windows.Options options) { return new Window(title,width,x,y,body,options); }
        public Window template(Windows.Template next) {
            return framed(new Windows.Options(next,frame.movable(),frame.close(),frame.toggle(),frame.folded(),frame.slide()));
        }
        public Window onClose(Runnable action) {
            return framed(new Windows.Options(frame.template(),frame.movable(),Objects.requireNonNull(action),frame.toggle(),frame.folded(),frame.slide()));
        }
        public Window {
            if (width < 140 || width > 1600) throw new IllegalArgumentException("Invalid window width");
            Objects.requireNonNull(title);
            Objects.requireNonNull(body);
            Objects.requireNonNull(frame);
            checkIds(body,new HashSet<>(List.of("frame.close","frame.toggle")));
        }
    }
    private static void checkIds(Widget node,Set<String> ids) {
        if (node instanceof Box b) b.children.forEach(child -> checkIds(child,ids));
        if (node instanceof Sized sized) checkIds(sized.child(),ids);
        if (node instanceof Flex flex) checkIds(flex.child(),ids);
        if (node instanceof Scroll scroll) checkIds(scroll.content,ids);
        String id = node instanceof Button b ? b.id : node instanceof Input input ? input.id : node instanceof Slot s ? s.id : "";
        if (!id.isEmpty() && !ids.add(id)) throw new IllegalArgumentException("Duplicate control "+id);
    }
    public static String shorten(String text,int max) {
        if (max<2) throw new IllegalArgumentException("Invalid length");
        return text.codePointCount(0,text.length())<=max ? text : text.substring(0,text.offsetByCodePoints(0,max-1))+"…";
    }
    public static Box section(String title,boolean open,Runnable toggle,Widget... content) {
        return column(button((open?"− ":"+ ")+title,toggle),open ? column(content) : column());
    }
    public static Box pair(String key,Object value) { return row(label(key),label(String.valueOf(value))); }
    public static Box stat(String key,Object value,String detail) { return column(heading(key),label(String.valueOf(value)),label(detail)); }
    public static Label badge(String status) { return label("["+status+"]"); }
    public static Label progress(long value,long total) {
        if (total<=0) return label("—");
        long n=Math.clamp(value,0L,total);
        int ticks=(int)Math.round(10.0*n/total);
        return label("["+"=".repeat(ticks)+".".repeat(10-ticks)+"] "+n+" / "+total);
    }
    public static Box confirm(String message,Runnable accept,Runnable cancel) {
        return column(label(message),row(button("Confirmer",accept),button("Annuler",cancel)));
    }
    public enum Status { LOADING, ERROR, UNAVAILABLE, SUCCESS }
    public static Box notice(Status status,String message,Runnable retry) {
        return column(badge(status.name()),label(message),
            button("Réessayer",status==Status.ERROR || status==Status.UNAVAILABLE,retry));
    }
    public static <T> Box table(List<T> records,Predicate<T> filter,Comparator<T> order,
            int index,int size,Function<T,Widget> render,IntConsumer select) {
        return page(records.stream().filter(filter).sorted(order).toList(),index,size,render,select);
    }
    public static Label label(String text) { return new Label(text, null); }
    public static Label heading(String text) { return new Label(text, TITLE_STYLE); }
    public static Label themed(String style, String text) { return new Label(text, style, ""); }
    public static Label themed(String style, String text, String align) { return new Label(text, style, align); }
    public static Spacer spacer(int width, int height) { return new Spacer(width, height); }
    public static Sized cell(int width, Widget child) { return new Sized(width, child); }
    public static Button toggle(String text, boolean on, Runnable change) {
        return button((on ? "[x] " : "[ ] ") + text, change);
    }
    public static Box stepper(String text, int value, Runnable minus, Runnable plus) {
        return row(button("-", minus), label(text + " " + value), button("+", plus));
    }
    public static Button button(String text, Runnable click) { return new Button(text, click); }
    public static Button button(String text, boolean enabled, Runnable click) {
        return new Button(text, click, enabled);
    }
    public static Box tabs(List<String> labels, int selected, IntConsumer select) {
        Objects.checkIndex(selected, labels.size());
        Widget[] buttons = new Widget[labels.size()];
        for (int i = 0; i < labels.size(); i++) {
            int index = i;
            buttons[i] = button(labels.get(i), i != selected, () -> select.accept(index));
        }
        return row(buttons);
    }
    public static Box numberField(String name, int value, int min, int max, IntConsumer edit) {
        if (value < min || value > max) throw new IllegalArgumentException("Invalid range for " + name);
        return row(button("-", value > min, () -> edit.accept(value - 1)),
                   label(name + " " + value), button("+", value < max, () -> edit.accept(value + 1)));
    }
    public static Box choice(List<String> options, int index, IntConsumer edit) {
        Objects.checkIndex(index, options.size());
        return row(button("<", index > 0, () -> edit.accept(index - 1)),
                   label(options.get(index)), button(">", index < options.size()-1, () -> edit.accept(index + 1)));
    }
    public static <T> Box page(List<T> items, int requested, int size, Function<T, Widget> render, IntConsumer select) {
        if (size < 1) throw new IllegalArgumentException("Page size must be positive");
        int last = Math.max(0, items.size()-1) / size;
        int index = Math.clamp(requested, 0, last);
        List<Widget> rows = new ArrayList<>();
        if (items.isEmpty()) rows.add(label("Aucun résultat"));
        items.stream().skip((long)index * size).limit(size).map(render).forEach(rows::add);
        if (last > 0) rows.add(row(button("<", index > 0, () -> select.accept(index - 1)),
            label((index+1) + " / " + (last+1)), button(">", index < last, () -> select.accept(index + 1))));
        return new Box(false, rows);
    }
    public static Box row(Widget... children) { return new Box(true, List.of(children)); }
    public static Box column(Widget... children) { return new Box(false, List.of(children)); }
    public static Window window(String title, int width, int x, int y, Widget... children) {
        return new Window(title, width, x, y, column(children));
    }
}
