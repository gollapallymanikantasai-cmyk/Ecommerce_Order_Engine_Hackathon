package services;

import models.AuditLog;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

public class AuditService {

    // Immutable append-only log
    private static final List<AuditLog> logs = new ArrayList<>();

    public static synchronized void log(String message) {
        logs.add(new AuditLog(message));
    }

    public static synchronized List<AuditLog> getLogs() {
        return Collections.unmodifiableList(new ArrayList<>(logs));
    }

    public static synchronized void printAll() {
        if (logs.isEmpty()) {
            System.out.println("  No logs yet.");
            return;
        }
        logs.forEach(System.out::println);
    }
}
