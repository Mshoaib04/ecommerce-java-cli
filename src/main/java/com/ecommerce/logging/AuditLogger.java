package com.ecommerce.logging;

import com.ecommerce.model.AuditLog;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

public class AuditLogger {
    private final List<AuditLog> logs = new ArrayList<>();

    public synchronized void log(String userId, String action, String details) {
        AuditLog entry = new AuditLog(userId, action, details);
        logs.add(entry);
        System.out.println("  [LOG] " + entry);
    }

    public List<AuditLog> getLogs() { return Collections.unmodifiableList(logs); }

    public void printAll() {
        System.out.println("\n=== Audit Log (" + logs.size() + " entries) ===");
        logs.forEach(System.out::println);
    }

    public void printByUser(String userId) {
        System.out.println("\n=== Audit Log for user: " + userId + " ===");
        logs.stream().filter(l -> l.getUserId().equals(userId)).forEach(System.out::println);
    }
}
