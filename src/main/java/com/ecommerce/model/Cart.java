package com.ecommerce.model;

import java.util.HashMap;
import java.util.Map;
import java.util.Collection;

public class Cart {
    private final String userId;
    private final Map<String, CartItem> items = new HashMap<>();

    public Cart(String userId) { this.userId = userId; }

    public String getUserId() { return userId; }
    public Map<String, CartItem> getItems() { return items; }
    public Collection<CartItem> getItemList() { return items.values(); }
    public boolean isEmpty() { return items.isEmpty(); }

    public void addItem(CartItem item) { items.put(item.getProductId(), item); }
    public void removeItem(String productId) { items.remove(productId); }
    public CartItem getItem(String productId) { return items.get(productId); }
    public boolean hasItem(String productId) { return items.containsKey(productId); }
    public void clear() { items.clear(); }

    public double getSubtotal(Map<String, Product> products) {
        return items.values().stream()
                .mapToDouble(i -> products.get(i.getProductId()).getPrice() * i.getQuantity())
                .sum();
    }

    @Override
    public String toString() {
        if (items.isEmpty()) return "  [Cart is empty]";
        StringBuilder sb = new StringBuilder();
        items.values().forEach(i -> sb.append("  ").append(i).append("\n"));
        return sb.toString();
    }
}
