package sdk;

public interface Mod extends AutoCloseable {
    default void open(Context context) {}
    UI.Window build();
    default boolean visible() { return true; }
    /** While present, this confirmation replaces only this mod's windows and actions. */
    default UI.Window modal() { return null; }
    default java.util.List<Extensions.Change> extensions() { return java.util.List.of(); }
    default java.util.Map<String,UI.Window> windows() { return java.util.Map.of(); }
    default void close() {}
}
