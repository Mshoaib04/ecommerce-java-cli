package com.ecommerce.event;

import java.util.*;
import java.util.concurrent.ConcurrentLinkedQueue;
import java.util.function.Consumer;

public class EventBus {
    private static final EventBus INSTANCE = new EventBus();
    private final Queue<AppEvent> eventQueue = new ConcurrentLinkedQueue<>();
    private final Map<AppEvent.Type, List<Consumer<AppEvent>>> listeners = new EnumMap<>(AppEvent.Type.class);

    private EventBus() {}
    public static EventBus getInstance() { return INSTANCE; }

    public void subscribe(AppEvent.Type type, Consumer<AppEvent> listener) {
        listeners.computeIfAbsent(type, k -> new ArrayList<>()).add(listener);
    }

    public void publish(AppEvent event) {
        eventQueue.add(event);
        System.out.println("  " + event);
        dispatch(event);
    }

    private void dispatch(AppEvent event) {
        List<Consumer<AppEvent>> handlers = listeners.getOrDefault(event.getType(), Collections.emptyList());
        for (Consumer<AppEvent> handler : handlers) {
            try { handler.accept(event); }
            catch (Exception e) { System.err.println("[EventBus] Handler error: " + e.getMessage()); }
        }
    }

    public List<AppEvent> getHistory() { return new ArrayList<>(eventQueue); }

    public void printHistory() {
        System.out.println("\n=== Event History (" + eventQueue.size() + " events) ===");
        eventQueue.forEach(System.out::println);
    }
}
