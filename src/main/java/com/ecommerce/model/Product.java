package com.ecommerce.model;

import java.util.concurrent.locks.ReentrantLock;

public class Product {
    private final String id;
    private String name;
    private double price;
    private int stock;
    private int reservedStock;
    private final ReentrantLock lock = new ReentrantLock();

    public Product(String id, String name, double price, int stock) {
        this.id = id;
        this.name = name;
        this.price = price;
        this.stock = stock;
        this.reservedStock = 0;
    }

    public ReentrantLock getLock() { return lock; }
    public String getId() { return id; }
    public String getName() { return name; }
    public double getPrice() { return price; }
    public int getStock() { return stock; }
    public int getReservedStock() { return reservedStock; }
    public int getAvailableStock() { return stock - reservedStock; }

    public void setName(String name) { this.name = name; }
    public void setPrice(double price) { this.price = price; }

    public boolean reserve(int qty) {
        lock.lock();
        try {
            if (getAvailableStock() >= qty) {
                reservedStock += qty;
                return true;
            }
            return false;
        } finally { lock.unlock(); }
    }

    public void releaseReservation(int qty) {
        lock.lock();
        try {
            reservedStock = Math.max(0, reservedStock - qty);
        } finally { lock.unlock(); }
    }

    public void deductStock(int qty) {
        lock.lock();
        try {
            stock = Math.max(0, stock - qty);
            reservedStock = Math.max(0, reservedStock - qty);
        } finally { lock.unlock(); }
    }

    public void restoreStock(int qty) {
        lock.lock();
        try {
            stock += qty;
        } finally { lock.unlock(); }
    }

    public void updateStock(int newStock) {
        if (newStock < 0) throw new IllegalArgumentException("Stock cannot be negative");
        lock.lock();
        try { this.stock = newStock; } finally { lock.unlock(); }
    }

    @Override
    public String toString() {
        return String.format("[%s] %-20s $%-8.2f Stock: %-4d Reserved: %-4d Available: %d",
                id, name, price, stock, reservedStock, getAvailableStock());
    }
}
