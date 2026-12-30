import sdk.UI.*;
import static sdk.UI.*;
import sdk.WindowLayout;
import sdk.Typography;
import sdk.WindowLayout.*;
import java.util.Locale;
import java.util.function.Consumer;

// WAKFU 1.94.3. Only this bridge needs the default-package Xulor widget names.
public final class NativeDialog implements fQh {
    record Request(Window window, Consumer<Runnable> dispatch,String owner) {}
    private static final ThreadLocal<String> focus=new ThreadLocal<>();
    static final ThreadLocal<Request> active = new ThreadLocal<>();
    private fQp map;
    private Consumer<Runnable> dispatch;
    private int index;
    private final java.util.Map<fNk,Slot> slots=new java.util.IdentityHashMap<>();
    private fJn dragging;

    static Runnable insert(fJG parent,sdk.Extensions.Insert spec,Consumer<Runnable> dispatch) {
        var ui=new NativeDialog();
        ui.map=parent.getElementMap();
        ui.dispatch=dispatch;
        var b=ui.buttonWidget(spec.button(),spec.width());
        Runnable remove=()->{ if (b.getParent()==parent) parent.k(b); };
        try {
            ui.place(parent,b,new Rect(spec.left(),spec.top(),spec.width(),spec.height()),parent.getHeight(),false);
            b.onChildrenAdded();
            return remove;
        } catch (RuntimeException e) { remove.run(); throw e; }
    }

    public fQf a(fQr registry, fQp elements) {
        Request request = active.get();
        Window w = request.window();
        dispatch = request.dispatch();
        map = elements;
        fNq root = new fNq();
        root.aVJ();
        root.setElementMap(map);
        map.a("root", root);
        Plan plan=WindowLayout.plan(w);
        var frame=w.frame();
        root.setPack(false);
        root.setMovable(frame.movable());
        root.setStickWithinRootContainer(true);
        dimensions(root,new Rect(0,0,plan.width(),plan.height()));
        root.setX(w.x());
        root.setY(w.y());
        root.gIo();
        layout(root);

        // Paint the frame independently. Theme insets never shrink the usable layout twice.
        background(root,frame.template().background,new Rect(0,0,plan.width(),plan.height()),plan.height());
        fJG handle;
        if (frame.movable()) {
            fNr drag=new fNr();
            drag.aVJ();
            handle=drag;
        } else handle=fJG.checkOut();
        handle.setElementMap(map);
        place(root,handle,plan.header(),plan.height());
        layout(handle);
        background(handle,frame.template().header,plan.header(),plan.header().height());
        handle.onChildrenAdded();

        fKf title=new fKf();
        title.aVJ();
        title.setElementMap(map);
        title.setStyle(TITLE_STYLE);
        title.setAlign(fIR.uCC);
        title.setNonBlocking(true);
        String shownTitle=WindowLayout.titleText(w.title(),plan.title().width());
        title.setText(shownTitle);
        if (!shownTitle.equals(w.title())) tooltip(handle,w.title());
        place(root,title,plan.title(),plan.height());
        title.onChildrenAdded();
        if (plan.toggle()!=null) headerAction(root,plan.toggle(),plan.height(),
            frame.folded()?"plusTertiary":"minusTertiary",frame.toggle());
        if (plan.close()!=null) headerAction(root,plan.close(),plan.height(),"crossTertiary",frame.close());
        if (plan.body()!=null) add(root,plan.body(),plan.height());
        root.onChildrenAdded();
        return root;
    }

    private void background(fJG parent,String style,Rect bounds,int height) {
        fJG skin=fJG.checkOut();
        skin.setElementMap(map);
        skin.setStyle(style);
        skin.setNonBlocking(true);
        place(parent,skin,bounds,height);
        skin.onChildrenAdded();
    }

    private void headerAction(fJG parent,Rect bounds,int height,String style,Runnable click) {
        fJn b=buttonWidget(button("",click).styled(style),bounds.width());
        place(parent,b,bounds,height);
        b.onChildrenAdded();
    }

    private void layout(fJG parent) {
        gaP layout=new gaP();
        layout.aVJ();
        layout.setAdaptToContentSize(false);
        parent.b(layout);
        layout.gIo();
        layout.onChildrenAdded();
    }

    private void dimensions(fNk widget,Rect r) {
        widget.setExpandable(false);
        widget.setShrinkable(false);
        widget.setPrefSize(new gbN(r.width(),r.height()));
        widget.setMinSize(new gbN(r.width(),r.height()));
        widget.setMaxSize(new gbN(r.width(),r.height()));
        widget.setSize(r.width(),r.height());
    }

    private void place(fJG parent,fNk widget,Rect r,int parentHeight) {
        place(parent,widget,r,parentHeight,true);
    }
    private void place(fJG parent,fNk widget,Rect r,int parentHeight,boolean register) {
        dimensions(widget,r);
        if (register) map.a("widget"+index++,widget);
        parent.b(widget);
        widget.gIo();
        if (parent instanceof fLI) return; // the scrolling viewport owns its content position
        gaQ position=new gaQ();
        position.aVJ();
        position.setElementMap(map);
        position.setX(r.x());
        position.setY(r.bottom(parentHeight));
        position.setSize(new gbN(r.width(),r.height()));
        widget.b(position);
        position.gIo();
        position.onChildrenAdded();
    }

    private static fIR align(String value) {
        if (value == null || value.isEmpty()) return null;
        return switch (value.toLowerCase(Locale.ROOT)) {
            case "center" -> fIR.uCC;
            case "right", "east" -> fIR.uCD;
            case "left", "west" -> fIR.uCB;
            default -> null;
        };
    }

    private void tooltip(fNk owner,String message) {
        gaY popup=new gaY();
        popup.aVJ();
        popup.setElementMap(map);
        owner.setPopup(popup);
        popup.gIo();
        fKf detail=new fKf();
        detail.aVJ();
        detail.setElementMap(map);
        detail.setStyle("wipLight14");
        detail.setMultiline(true);
        detail.setText(Typography.wrap(label(message).maxLines(100),360).text());
        popup.b((fQf)detail);
        detail.gIo();
        detail.onChildrenAdded();
        popup.onChildrenAdded();
    }

    private fJn buttonWidget(Button button,int width) {
        fJn b=new fJn();
        b.aVJ();
        b.setElementMap(map);
        b.setStyle(button.style().isBlank()?"secondaryMedium":button.style());
        String caption=WindowLayout.buttonText(button.text(),width);
        if (!caption.isEmpty()) b.setText(caption);
        if (!button.tooltip().isBlank()) tooltip(b,button.tooltip());
        else if (!caption.equals(button.text())) tooltip(b,button.text());
        fIR alignment=align(button.align());
        if (alignment!=null) b.setAlign(alignment);
        b.setEnabled(button.enabled());
        if (button.enabled()) b.a(new fVy().gPr(),event->{ dispatch.accept(button.click());return true; },false);
        return b;
    }

    private fMm editor(Input input) {
        fMm field=new fMm();
        field.aVJ();
        field.setElementMap(map);
        field.setEditable(true);
        field.setMaxCharacters(input.limit());
        if (!input.style().isEmpty()) field.setStyle(input.style());
        field.setText(input.value());
        if (input.live()) {
            String key=active.get().owner()+":"+input.id();
            field.setSelectOnFocus(false);
            field.a(new fVs().gPr(),event->{
                String value=field.getText();
                if (value!=null && !value.equals(input.value()) && value.length()<=input.limit()) {
                    dispatch.accept(()->{
                        input.submit().accept(value);
                        focus.set(key);
                        aAJ.bVc().i(focus::remove);
                    });
                }
                return false;
            },false);
            if (key.equals(focus.get())) {
                focus.remove();
                aAJ.bVc().i(()->{ if (field.isInWidgetTree()) field.setFocused(true); });
            }
        }
        return field;
    }

    private void add(fJG parent,Node item,int parentHeight) {
        Widget node=item.widget();
        Rect r=item.bounds();
        int width=r.width();
        fNk widget;
        if (node instanceof Spacer) return;
        if (node instanceof Slot slot) {
            fJn b=new fJn();
            b.aVJ();
            b.setElementMap(map);
            b.setStyle("secondaryMedium");
            String caption=WindowLayout.buttonText(slot.text(),width);
            b.setText(caption);
            slots.put(b,slot);
            b.a(new fVG().gPr(),e->{ cancelDrag(); return false; },false);
            b.a(new fVB().gPr(),e->{
                if (dragging==null) { dragging=b; b.setText("↔ "+caption); }
                return true;
            },false);
            b.a(new fVH().gPr(),e->{
                if (dragging==null) return false;
                Slot source=slots.get(dragging);
                cancelDrag();
                fQs over=fKt.getInstance().getMouseOver();
                while (over!=null && !slots.containsKey(over)) over=over.getParent();
                Slot target=slots.get(over);
                if (target!=null && target.accepts(source)) dispatch.accept(target.transfer(source));
                return true;
            },false);
            widget=b;
        } else if (node instanceof Input input) {
            fMm field=editor(input);
            if (item.children().isEmpty()) {
                place(parent,field,r,parentHeight);
                field.onChildrenAdded();
                return;
            }
            fJG line=fJG.checkOut();
            line.setElementMap(map);
            place(parent,line,r,parentHeight);
            layout(line);
            place(line,field,item.children().getFirst().bounds(),r.height());
            field.onChildrenAdded();
            Rect action=item.children().getLast().bounds();
            var submit=buttonWidget(button(input.action(),()->input.submit().accept(field.getText())),action.width());
            place(line,submit,action,r.height());
            submit.onChildrenAdded();
            line.onChildrenAdded();
            return;
        } else if (node instanceof Picture picture) {
            fKx image=new fKx();
            image.aVJ();
            image.setElementMap(map);
            image.setPrefSize(new gbN(Math.min(picture.width(),width),picture.height()));
            image.setImagePath("jar:file:./contents/gui_jar/gui.jar!/"+picture.path());
            widget=image;
        } else if (node instanceof Hint hint) {
            fKf label=new fKf();
            label.aVJ();
            label.setElementMap(map);
            label.setText(hint.title());
            tooltip(label,hint.help());
            widget=label;
        } else if (node instanceof Scroll scroll) {
            fLI viewport=new fLI();
            viewport.aVJ();
            viewport.setElementMap(map);
            viewport.setEnableScrollBar(true);
            viewport.setPrefSize(new gbN(width,scroll.height()));
            widget=viewport;
        } else if (node instanceof Label label) {
            fKf text = new fKf();
            text.aVJ();
            text.setElementMap(map);
            String style=label.style();
            text.setStyle(TITLE_STYLE.equals(style)?"wipTitleLight21Bordered":
                style==null || style.isBlank()?"wipLight14":style);
            text.setMultiline(true);
            var lines=Typography.wrap(label,width);
            text.setText(lines.text());
            if (lines.clipped()) tooltip(text,label.text());
            fIR alignment=align(label.align());
            if (alignment!=null) text.setAlign(alignment);
            widget=text;
        } else if (node instanceof Button button) {
            widget=buttonWidget(button,width);
        } else {
            widget=fJG.checkOut();
            widget.setElementMap(map);
            if (node instanceof Box box && !box.style().isEmpty()) widget.setStyle(box.style());
        }
        place(parent,widget,r,parentHeight);
        if (node instanceof Box) layout((fJG)widget);
        for (Node child:item.children()) add((fJG)widget,child,r.height());
        widget.onChildrenAdded();
    }
    private void cancelDrag() {
        if (dragging!=null) {
            dragging.setText(WindowLayout.buttonText(slots.get(dragging).text(),dragging.getWidth()));
            dragging=null;
        }
    }
}
