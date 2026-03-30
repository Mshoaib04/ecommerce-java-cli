package com.ecommerce.util;

import com.ecommerce.service.ProductService;

public class DataSeeder {

    public static void seed(ProductService ps) {
        System.out.println("  Seeding demo data...");
        ps.addProduct("P001", "Laptop Pro 15",      1299.99, 10);
        ps.addProduct("P002", "Wireless Mouse",        29.99, 50);
        ps.addProduct("P003", "Mechanical Keyboard",   89.99, 20);
        ps.addProduct("P004", "USB-C Hub",             49.99, 15);
        ps.addProduct("P005", "Monitor 4K 27\"",      499.99,  5);
        ps.addProduct("P006", "Webcam HD",             79.99,  3);  // low stock demo
        ps.addProduct("P007", "Headphones ANC",       199.99,  8);
        ps.addProduct("P008", "SSD 1TB",              109.99, 25);
        System.out.println("  ✓ 8 products seeded.");
    }
}
