package network.nettool;

import java.awt.Button;
import java.awt.Color;
import java.awt.Cursor;
import java.awt.Image;
import java.awt.image.BufferedImage;
import java.lang.reflect.Field;
import java.util.StringJoiner;
import network.common.Arc;
import network.common.Node;
import sun.misc.Unsafe;

/** Runs the unchanged Java network canvas without opening the AWT frame. */
public final class NetworkReference extends NetCanvas {
    private final FrameStub frame;

    private NetworkReference(FrameStub frame) {
        super(frame);
        this.frame = frame;
    }

    @Override public Image createImage(int width, int height) {
        return new BufferedImage(width, height, BufferedImage.TYPE_INT_RGB);
    }

    static final class FrameStub extends NetFrame {
        double lower, upper;
        @Override public void setCursor(Cursor cursor) {}
        @Override public void setCounter(int score) {}
        @Override public void setMu(double low, double high) { lower = low; upper = high; }
    }

    static final class ButtonStub extends Button {
        @Override public void setBackground(Color color) {}
    }

    private Object read(String name) throws ReflectiveOperationException {
        Field field = NetCanvas.class.getDeclaredField(name);
        field.setAccessible(true);
        return field.get(this);
    }

    private String state(Node[] nodes, Arc[] arcs)
            throws ReflectiveOperationException {
        int count = (int) read("m"), edgeCount = (int) read("n");
        StringJoiner vertices = new StringJoiner(",", "[", "]");
        StringJoiner edges = new StringJoiner(",", "[", "]");
        for (int i = 0; i < count; i++) {
            Node node = nodes[i];
            vertices.add("[" + node.xcoord + "," + node.ycoord + "," + node.supply
                + "," + node.supplybar + "," + node.y + "," + node.ybar + "]");
        }
        for (int i = 0; i < edgeCount; i++) {
            Arc arc = arcs[i];
            edges.add("[" + (arc.tail.name.charAt(0)-'a') + "," + (arc.head.name.charAt(0)-'a')
                + "," + arc.treeflag + "," + arc.cost + "," + arc.costbar
                + "," + arc.x + "," + arc.xbar + "]");
        }
        var graphics = createImage(530,300).getGraphics();
        paint(graphics);
        graphics.dispose();
        return "{\"nodes\":" + vertices + ",\"arcs\":" + edges
            + ",\"objective\":" + objValue(nodes[0])
            + ",\"bounds\":[" + frame.lower + "," + frame.upper + "]"
            + ",\"optimal\":" + check(this::ck_opt)
            + ",\"primal\":" + check(this::ck_p_infeas)
            + ",\"dual\":" + check(this::ck_d_infeas) + "}";
    }

    private boolean check(Runnable operation) {
        int baseline = counter;
        Thread.currentThread().interrupt(); // Skip the Java wrong-answer flash delay.
        operation.run();
        Thread.interrupted();
        boolean correct = counter == baseline;
        counter = baseline;
        return correct;
    }

    private void record(int count, int seed) throws ReflectiveOperationException {
        addnode(250, 150);
        setEffect(PIVOT);
        setSeed(seed);
        genrand(count);
        Node[] nodes = (Node[]) read("nodes");
        Arc[] arcs = (Arc[]) read("arcs");
        int edgeCount = (int) read("n");
        String generated = state(nodes, arcs);
        int entering = 0;
        while (entering < edgeCount && arcs[entering].treeflag) entering++;
        int leaving = -1;
        if (entering < edgeCount) {
            Arc next = arcs[entering];
            findCycle(next.head, next.tail);
            Arc edge = ((Arc[]) read("cycle"))[0];
            for (int i = 0; i < edgeCount; i++) {
                if (arcs[i] == edge) leaving = i;
            }
            arcs[leaving].treeflag = false;
            next.treeflag = true;
            if (adjust_tree()) throw new AssertionError("Reference pivot produced an invalid tree.");
            calc_tree_vars(nodes[0]);
            calc_nontree_vars();
            calc_tree_vars(nodes[0]);
        }
        String pivoted = state(nodes, arcs);
        newSupply(nodes[1], -5);
        newCost(arcs[edgeCount-1], -8);
        System.out.println("{\"entering\":" + entering + ",\"leaving\":" + leaving
            + ",\"generated\":" + generated + ",\"pivoted\":" + pivoted
            + ",\"edited\":" + state(nodes, arcs) + "}");
    }

    public static void main(String[] args) throws ReflectiveOperationException {
        Field field = Unsafe.class.getDeclaredField("theUnsafe");
        field.setAccessible(true);
        Unsafe allocator = (Unsafe) field.get(null);
        var frame = (FrameStub) allocator.allocateInstance(FrameStub.class);
        frame.opt_button = (Button) allocator.allocateInstance(ButtonStub.class);
        frame.p_infeas_button = frame.d_infeas_button = frame.opt_button;
        new NetworkReference(frame).record(Integer.parseInt(args[0]), Integer.parseInt(args[1]));
    }
}
