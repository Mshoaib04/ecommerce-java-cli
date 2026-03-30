package com.ecommerce.model;

public class OrderItem {
    private final String productId;
    private final String productName;
    private int quantity;
    private final double unitPrice;
    private boolean returned;
    private int returnedQty;

    public OrderItem(String productId, String productName, int quantity, double unitPrice) {
        this.productId = productId;
        this.productName = productName;
        this.quantity = quantity;
        this.unitPrice = unitPrice;
        this.returned = false;
        this.returnedQty = 0;
    }

    public String getProductId() { return productId; }
    public String getProductName() { return productName; }
    public int getQuantity() { return quantity; }
    public double getUnitPrice() { return unitPrice; }
    public double getLineTotal() { return quantity * unitPrice; }
    public boolean isReturned() { return returned; }
    public int getReturnedQty() { return returnedQty; }

    public void markReturned(int qty) {
        this.returnedQty += qty;
        if (returnedQty >= quantity) this.returned = true;
    }

    @Override
    public String toString() {
        return String.format("  %-10s %-20s x%-3d @ $%-8.2f = $%.2f%s",
                productId, productName, quantity, unitPrice, getLineTotal(),
                returned ? " [RETURNED]" : "");
    }
}
