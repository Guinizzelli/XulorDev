package sdk;

import java.util.*;
import java.util.function.*;
import java.util.concurrent.*;
import java.util.concurrent.atomic.*;
import java.time.Duration;

/** One context per loaded version. Use only from mod callbacks on the UI thread. */
public final class Context implements AutoCloseable {
    private final Map<String,String> values;
    private final Map<String,List<Consumer<String>>> handlers;
    private final BiConsumer<String,String> publish;
    private final Consumer<Runnable> update;
    private final ScheduledThreadPoolExecutor clock = new ScheduledThreadPoolExecutor(1,
        Thread.ofPlatform().daemon().name("Xulor timer").factory());
    private volatile boolean closed;

    private final String modId;
    public Settings settings(String profile,int version,BiConsumer<Integer,Map<String,String>> migration) throws java.io.IOException {
        String root=System.getProperty("xulor.data");
        return new Settings(root==null ? null : java.nio.file.Path.of(root),profile,modId,version,migration);
    }
    public Context(String modId, Map<String,String> values, Map<String,List<Consumer<String>>> handlers,
                   BiConsumer<String,String> publish, Consumer<Runnable> update) {
        this.values = values;
        this.modId = modId;
        this.handlers = handlers;
        this.publish = publish;
        this.update = update;
        clock.setRemoveOnCancelPolicy(true);
    }

    public String get(String key, String fallback) { return values.getOrDefault(key, fallback); }
    public int number(String key, int fallback) {
        try { return Integer.parseInt(values.get(key)); }
        catch (NumberFormatException ignored) { return fallback; }
    }
    public void put(String key, String value) { values.put(Objects.requireNonNull(key), Objects.requireNonNull(value)); }
    public void put(String key, int value) { put(key, Integer.toString(value)); }
    public void forget(String key) { values.remove(key); }

    /** Subscribe in Mod.open. The loader releases subscriptions on unload. */
    public AutoCloseable on(String topic, Consumer<String> callback) {
        var list = handlers.computeIfAbsent(Objects.requireNonNull(topic), k -> new ArrayList<>());
        list.add(Objects.requireNonNull(callback));
        return () -> list.remove(callback);
    }
    public void emit(String topic, String value) { publish.accept(Objects.requireNonNull(topic), Objects.requireNonNull(value)); }

    public record Topic<T>(String name, Function<T,String> encode, Function<String,T> decode) {}
    public <T> void emit(Topic<T> topic, T value) { emit(topic.name(),topic.encode().apply(value)); }
    public <T> AutoCloseable on(Topic<T> topic, Consumer<T> callback) {
        return on(topic.name(), raw -> callback.accept(topic.decode().apply(raw)));
    }

    public AutoCloseable after(Duration delay,Runnable action) { return schedule(delay,false,action); }
    public AutoCloseable every(Duration interval,Runnable action) { return schedule(interval,true,action); }
    private AutoCloseable schedule(Duration interval,boolean repeat,Runnable action) {
        long ms = interval.toMillis();
        if (ms<1 || closed) throw new IllegalArgumentException("Invalid interval or closed context");
        AtomicBoolean waiting=new AtomicBoolean(), cancelled=new AtomicBoolean();
        Runnable task = () -> {
            if (!closed && !cancelled.get() && waiting.compareAndSet(false,true))
                update.accept(() -> {
                    try { if (!closed && !cancelled.get()) action.run(); }
                    finally { waiting.set(false); }
                });
        };
        Future<?> future = repeat ? clock.scheduleWithFixedDelay(task,ms,ms,TimeUnit.MILLISECONDS)
                                  : clock.schedule(task,ms,TimeUnit.MILLISECONDS);
        return () -> { cancelled.set(true); future.cancel(false); };
    }

    public int pendingTasks() { return clock.getQueue().size(); }
    public void close() {
        closed=true;
        clock.shutdownNow();
        handlers.clear();
    }
}
