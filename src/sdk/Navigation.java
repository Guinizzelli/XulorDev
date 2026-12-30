package sdk;

import java.util.*;
import java.text.MessageFormat;
import static sdk.UI.*;

/** Each key is namespaced. History only contains currently available screens. */
public final class Navigation {
    private final Context ctx;
    private final String key;
    private final Set<String> routes;
    private final List<String> history = new ArrayList<>();
    public Navigation(Context ctx,String key,String home,String... others) {
        this.ctx=ctx;
        this.key=key;
        routes=new LinkedHashSet<>(List.of(others));
        routes.add(home);
        for (String id : routes) if (!id.matches("[A-Za-z0-9_-]+")) throw new IllegalArgumentException(id);
        for (String id : ctx.get(key+".path",home).split("/")) if (routes.contains(id)) history.add(id);
        if (history.isEmpty()) history.add(home);
        save();
    }
    private void save() { ctx.put(key+".path",String.join("/",history)); }
    public String current() { return history.getLast(); }
    public void go(String id) {
        if (!routes.contains(id)) throw new IllegalArgumentException(id);
        if (!current().equals(id)) history.add(id);
        if (history.size()>32) history.removeFirst();
        save();
    }
    public void back() { if (history.size()>1) history.removeLast(); save(); }
    public Button backButton(String text) { return button(text,history.size()>1,this::back); }
    public int tab(int count) {
        if (count<=0) throw new IllegalArgumentException("Tab count");
        return Math.clamp(ctx.number(key+"."+current()+".tab",0),0,count-1);
    }
    public void select(int index) { ctx.put(key+"."+current()+".tab",index); }
    public String filter() { return ctx.get(key+"."+current()+".filter",""); }
    public void filter(String value) { ctx.put(key+"."+current()+".filter",value); }

    public record Style(int width, int perPage, int maxTitle) {
        public static final Style NORMAL = new Style(420,6,48);
        public static final Style COMPACT = new Style(290,4,30);
        public Style {
            if (width<140 || width>1600 || perPage<1 || maxTitle<2) throw new IllegalArgumentException();
        }
        public Window panel(String title,int x,int y,Widget... body) {
            return window(shorten(title,maxTitle),width,x,y,body);
        }
    }

    public static final class Texts {
        private final Map<String,Map<String,String>> dictionary=new HashMap<>();
        private final Set<String> missing=new LinkedHashSet<>();
        private String language="en";
        public Texts add(String key,String french,String english) {
            dictionary.put(key, Map.of("fr",french,"en",english));
            return this;
        }
        public void language(String value) { language="fr".equals(value) ? "fr" : "en"; }
        public String get(String key,Object... values) {
            if (!dictionary.containsKey(key)) { missing.add(key); return "["+key+"]"; }
            return new MessageFormat(dictionary.get(key).get(language),Locale.forLanguageTag(language)).format(values);
        }
        public String count(String key,int n) {
            boolean singular = n==1 || language.equals("fr") && n==0;
            return get(key+(singular?".one":".many"),n);
        }
        public Set<String> missing() { return Set.copyOf(missing); }
    }
}
