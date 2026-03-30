package com.ecommerce.service;

import com.ecommerce.model.Product;
import com.ecommerce.logging.AuditLogger;

import java.util.*;

public class ProductService {
    private final Map<String, Product> products = new HashMap<>();
    private final AuditLogger logger;
    private static final int LOW_STOCK_THRESHOLD = 3;

    public ProductService(AuditLogger logger) { this.logger = logger; }

    public Product addProduct(String id, String name, double price, int stock) {
        if (products.containsKey(id))
            throw new IllegalArgumentException("Product ID already exists: " + id);
        if (stock < 0)
            throw new IllegalArgumentException("Stock cannot be negative");
        Product p = new Product(id, name, price, stock);
        products.put(id, p);
        logger.log("SYSTEM", "PRODUCT_ADDED", "id=" + id + " name=" + name + " stock=" + stock);
        return p;
    }

    public void updateStock(String id, int newStock) {
        Product p = getProduct(id);
        p.updateStock(newStock);
        logger.log("SYSTEM", "STOCK_UPDATED", "id=" + id + " newStock=" + newStock);
    }

    public void updatePrice(String id, double newPrice) {
        Product p = getProduct(id);
        p.setPrice(newPrice);
        logger.log("SYSTEM", "PRICE_UPDATED", "id=" + id + " newPrice=" + newPrice);
    }

    public Product getProduct(String id) {
        Product p = products.get(id);
        if (p == null) throw new NoSuchElementException("Product not found: " + id);
        return p;
    }

    public Map<String, Product> getAllProducts() { return Collections.unmodifiableMap(products); }

    public void printAllProducts() {
        if (products.isEmpty()) { System.out.println("  No products available."); return; }
        System.out.println("  ID         Name                 Price     Stock  Reserved Available");
        System.out.println("  " + "-".repeat(70));
        products.values().forEach(p -> System.out.println("  " + p));
        checkLowStock();
    }

    public void checkLowStock() {
        products.values().stream()
                .filter(p -> p.getAvailableStock() <= LOW_STOCK_THRESHOLD && p.getAvailableStock() > 0)
                .forEach(p -> System.out.println("  ⚠ LOW STOCK: " + p.getName() + " only " + p.getAvailableStock() + " left!"));
        products.values().stream()
                .filter(p -> p.getAvailableStock() == 0)
                .forEach(p -> System.out.println("  ✗ OUT OF STOCK: " + p.getName()));
    }

    public boolean exists(String id) { return products.containsKey(id); }
}
