package com.ecommerce.idempotency;

import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

public class IdempotencyStore {
    private final Map<String, String> store = new ConcurrentHashMap<>();

    public void put(String key, String orderId) { store.put(key, orderId); }
    public String get(String key) { return store.get(key); }
    public void remove(String key) { store.remove(key); }
    public boolean contains(String key) { return store.containsKey(key); }
}
