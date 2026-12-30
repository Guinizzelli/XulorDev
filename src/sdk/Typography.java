package sdk;

import java.awt.Font;
import java.awt.font.*;
import java.nio.file.*;
import java.text.*;
import java.util.*;
import java.util.jar.JarFile;
import java.util.regex.*;
import static sdk.UI.*;

/** Shared, headless estimates. Xulor can apply its own font hints and insets. */
public final class Typography {
    private Typography() {}
    private static final FontRenderContext FRC=new FontRenderContext(null,true,true);
    private static final Pattern SIZE=Pattern.compile("(?<!\\d)(1[0-9]|2[0-9]|3[0-2])(?!\\d)");
    private static final Font REGULAR=load("roboto",Font.PLAIN), BOLD=load("robotob",Font.BOLD);
    private static Font load(String name,int style) {
        var root=System.getProperty("xulor.fontRoot",".");
        Path jar=Path.of(root,"contents/gui_jar/gui.jar");
        if (Files.isRegularFile(jar)) {
            try (var file=new JarFile(jar.toFile())) {
                var entry=file.getJarEntry("theme/fonts/"+name+".ttf");
                if (entry!=null) try (var in=file.getInputStream(entry)) {
                    return Font.createFont(Font.TRUETYPE_FONT,in);
                }
            } catch (Exception ignored) { /* Portable SDK fallback. */ }
        }
        return new Font(Font.SANS_SERIF,style,14);
    }
    public static String family() { return REGULAR.getFamily(); }
    public static int size(Label label) {
        if (TITLE_STYLE.equals(label.style())) return 21;
        Matcher m=SIZE.matcher(Objects.toString(label.style(),""));
        return m.find()?Integer.parseInt(m.group()):14;
    }
    private static int pixels(Font f,String s) {
        return (int)Math.ceil(f.getStringBounds(s,FRC).getWidth());
    }
    public static int buttonWidth(String s) { return pixels(BOLD.deriveFont(15f),s)+30; }
    public static String fit(String text,int width,boolean title) {
        return clip(text,BOLD.deriveFont(title?22f:15f),Math.max(1,width-(title?8:24)),false);
    }
    private static String clip(String s,Font f,int width,boolean force) {
        if (!force && pixels(f,s)<=width) return s;
        var chars=BreakIterator.getCharacterInstance(Locale.ROOT);
        chars.setText(s);
        int last=0;
        for (int i=chars.next();i!=BreakIterator.DONE;i=chars.next()) {
            if (pixels(f,s.substring(0,i)+"…")>width) break;
            last=i;
        }
        return s.substring(0,last).stripTrailing()+"…";
    }
    public record Lines(String text,int height,boolean clipped) {}
    public static Lines wrap(Label label,int width) {
        int size=size(label);
        Font font=(size>=16 || Objects.toString(label.style(),"").contains("Bold")?BOLD:REGULAR).deriveFont((float)size);
        int available=Math.max(1,width-8), limit=label.lines();
        List<String> rows=new ArrayList<>();
        outer: for (String paragraph:label.text().split("\\R",-1)) {
            if (paragraph.isEmpty()) rows.add("");
            else if (pixels(font,paragraph)<=available) rows.add(paragraph);
            else {
                var run=new AttributedString(paragraph);
                run.addAttribute(TextAttribute.FONT,font);
                var measure=new LineBreakMeasurer(run.getIterator(),BreakIterator.getLineInstance(Locale.ENGLISH),FRC);
                var chars=BreakIterator.getCharacterInstance(Locale.ROOT);
                chars.setText(paragraph);
                while (measure.getPosition()<paragraph.length()) {
                    int start=measure.getPosition(), end=measure.nextOffset(available);
                    if (end<=start || !chars.isBoundary(end)) end=chars.following(Math.max(start,end-1));
                    rows.add(paragraph.substring(start,end).stripTrailing());
                    if (rows.size()>limit) break outer;
                    measure.setPosition(end);
                }
            }
            if (rows.size()>limit) break;
        }
        boolean clipped=rows.size()>limit;
        if (clipped) {
            rows.removeLast();
            rows.set(limit-1,clip(rows.getLast(),font,available,true));
        }
        return new Lines(String.join("\n",rows),(label.reserve()?limit:rows.size())*(size+5)+6,clipped);
    }
}
