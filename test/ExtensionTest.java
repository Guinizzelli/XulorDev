import java.util.*;
import java.util.function.Consumer;
import static sdk.UI.*;
import static sdk.Extensions.*;

public class ExtensionTest implements Attachments.Host<ExtensionTest.Host> {
    static class Host { String text="Original"; int buttons; boolean ready; }
    Host active;
    public Host find(Target target) { return active; }
    public String read(Host h) { return h.text; }
    public void write(Host h,String text) { h.text=text; }
    public Runnable attach(Host h,Insert i,Consumer<Runnable> dispatch) {
        if (!h.ready) return null;
        h.buttons++;
        return ()->h.buttons--;
    }
    static void check(boolean ok) { if (!ok) throw new AssertionError(); }
    static void rejects(Runnable r) {
        try { r.run(); throw new AssertionError(); } catch (IllegalArgumentException expected) {}
    }
    public static void main(String[] args) {
        var fake=new ExtensionTest();
        var a=new Attachments<>(fake);
        var icon=sidebar("show","starHudMenuButton",()->{});
        check(icon.fits(100,308) && !icon.fits(42,308));
        check(Attachments.place(icon,100,308,List.of()).equals(icon));
        var taken=new java.awt.Rectangle(54,264,36,36);
        var moved=Attachments.place(icon,100,308,List.of(taken));
        check(moved.fits(100,308) && !taken.intersects(moved.left(),moved.top(),36,36));
        check(Attachments.place(icon,100,308,List.of(new java.awt.Rectangle(0,0,100,308)))==null);
        var title=new Caption(new Target("dialog","title"),"Edited");
        a.replace("A",List.of(icon,title),Runnable::run);
        a.refresh();
        Host one=fake.active=new Host();
        a.refresh();
        check(one.buttons==0 && one.text.equals("Edited"));
        one.ready=true;
        a.refresh(); a.refresh();
        check(one.buttons==1);
        a.replace("A",List.of(icon),Runnable::run);
        check(one.text.equals("Original") && one.buttons==0);
        a.refresh();
        Host two=fake.active=new Host();
        two.ready=true;
        a.refresh();
        check(one.buttons==0 && two.buttons==1);
        a.replace("A",List.of(title),Runnable::run);
        a.refresh();
        two.text="External";
        a.replace("A",List.of(),null);
        check(two.buttons==0 && two.text.equals("External"));
        rejects(()->checked(List.of(icon,icon)));
        var x=slot("x","items","X",id->{});
        var y=slot("y","spells","Y",id->{});
        rejects(()->x.transfer(y));
        rejects(()->x.transfer(x));
        rejects(()->window("Bad",200,0,0,x,x));
        rejects(()->new Slide(0,0,-1));
        System.out.println("PASS attach, reopen, detach, ownership and drag constraints");
    }
}
