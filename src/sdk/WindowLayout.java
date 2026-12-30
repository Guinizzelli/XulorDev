package sdk;

import java.util.*;
import static sdk.UI.*;

/** Logical Xulor units. The renderer converts top-down coordinates once per parent. */
public final class WindowLayout {
    private WindowLayout() {}
    public static String titleText(String text,int width) { return Typography.fit(text,width,true); }
    public static String buttonText(String text,int width) { return Typography.fit(text,width,false); }
    public record Rect(int x,int y,int width,int height) {
        public Rect {
            if (width<1 || height<1 || x<0 || y<0) throw new IllegalArgumentException("Invalid rectangle");
        }
        public int bottom(int parentHeight) { return parentHeight-y-height; }
    }
    public record Node(Widget widget,Rect bounds,List<Node> children) {
        public Node { children=List.copyOf(children); }
        Node at(int x,int y) { return new Node(widget,new Rect(x,y,bounds.width,bounds.height),children); }
    }
    public record Plan(int width,int height,Rect header,Rect title,Rect toggle,Rect close,Node body) {}
    public static Plan plan(Window w) {
        var frame=w.frame();
        var theme=frame.template();
        int width=w.width(), h=theme.headerHeight;
        int pad=theme.padding, right=width-8;
        Rect close=null,toggle=null;
        if (frame.close()!=null) {
            close=new Rect(right-32,(h-32)/2,32,32);
            right-=36;
        }
        if (frame.toggle()!=null) {
            toggle=new Rect(right-32,(h-32)/2,32,32);
            right-=36;
        }
        int left=Math.min(width-right,Math.max(8,right-90));
        Rect title=new Rect(left,0,right-left,h);
        Node body=frame.folded()?null:measure(w.body(),width-2*pad,theme.gap).at(pad,h+theme.gap);
        int height=body==null?h:body.bounds.y+body.bounds.height+pad;
        return new Plan(width,height,new Rect(0,0,width,h),title,toggle,close,body);
    }

    private static int minWidth(Widget w) {
        if (w instanceof Slot) return 80;
        if (w instanceof Sized fixed) return fixed.width();
        if (w instanceof Spacer gap) return Math.max(1,gap.width());
        if (w instanceof Flex f) return f.minimum();
        if (w instanceof Button b) return Math.clamp(Typography.buttonWidth(b.text()),44,1600);
        if (w instanceof Input input) return input.action().isEmpty()?72:176;
        if (w instanceof Picture p) return p.width();
        return MIN_COLUMN;
    }
    private static int fixedWidth(Widget w) {
        if (w instanceof Sized s) return s.width();
        if (w instanceof Spacer s && s.width()>0) return s.width();
        return 0;
    }
    private static Node leaf(Widget w,int width,int height) {
        return new Node(w,new Rect(0,0,width,Math.max(1,height)),List.of());
    }
    public static Node measure(Widget w,int width,int gap) {
        if (width<1 || gap<0) throw new IllegalArgumentException("Layout dimensions");
        if (w instanceof Sized cell) return measure(cell.child(),Math.min(width,cell.width()),gap);
        if (w instanceof Flex f) return measure(f.child(),width,gap);
        if (w instanceof Slot) return leaf(w,width,44);
        if (w instanceof Spacer sp) return leaf(w,Math.min(width,Math.max(1,sp.width())),sp.height());
        if (w instanceof Picture image) return leaf(w,Math.min(width,image.width()),image.height());
        if (w instanceof Button button) return leaf(w,width,button.style().endsWith("Large")?46:38);
        if (w instanceof Input input) {
            if (input.action().isEmpty()) return leaf(w,width,34);
            int action=Math.clamp(Typography.buttonWidth(input.action()),78,400);
            boolean stacked=width<action+gap+72;
            int first=stacked?width:width-action-gap;
            return new Node(w,new Rect(0,0,width,stacked?72+gap:38),List.of(
                leaf(input.action(""),first,34).at(0,stacked?0:2),
                leaf(button(input.action(),()->{}),stacked?width:action,38).at(stacked?0:first+gap,stacked?34+gap:0)));
        }
        if (w instanceof Label label) {
            return leaf(w,width,Typography.wrap(label,width).height());
        }
        if (w instanceof Scroll scroll)
            return new Node(w,new Rect(0,0,width,scroll.height()),List.of(measure(scroll.content(),Math.max(1,width-20),gap)));
        if (!(w instanceof Box box)) return leaf(w,width,LABEL_HEIGHT);
        List<Widget> items=box.children();
        int n=items.size();
        if (n==0) return leaf(w,width,box.minHeight());
        long minimum=(long)(n-1)*gap;
        int flexible=0;
        for (Widget child:items) {
            minimum+=minWidth(child);
            if (fixedWidth(child)==0) flexible+=child instanceof Flex f?f.weight():1;
        }
        boolean row=box.horizontal() && minimum<=width;
        int extra=row?width-(int)minimum:0;
        int cursor=0,height=1;
        List<Node> nodes=new ArrayList<>();
        for (Widget child:items) {
            int cellWidth=width;
            if (row) {
                cellWidth=minWidth(child);
                if (fixedWidth(child)==0) {
                    int weight=child instanceof Flex f?f.weight():1;
                    int share=extra*weight/flexible;
                    flexible-=weight;
                    cellWidth+=share;
                    extra-=share;
                }
            }
            Node item=measure(child,cellWidth,gap);
            nodes.add(item.at(row?cursor:0,row?0:cursor));
            cursor+=gap+(row?cellWidth:item.bounds.height);
            height=Math.max(height,item.bounds.height);
        }
        if (row) for (int i=0;i<n;i++) {
            Node item=nodes.get(i);
            nodes.set(i,item.at(item.bounds.x,(height-item.bounds.height)/2));
        }
        return new Node(w,new Rect(0,0,width,Math.max(box.minHeight(),row?height:cursor-gap)),nodes);
    }
}
