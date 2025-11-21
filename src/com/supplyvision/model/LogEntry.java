package com.supplyvision.model;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;

public class LogEntry {

    public enum OperationType {
        CREATE,
        UPDATE,
        DELETE,
        SELL,
        ORDER
    }

    private final LocalDateTime timestamp;
    private final OperationType operation;
    private final String entityType;
    private final String details;

    public LogEntry(OperationType operation, String entityType, String details) {
        this.timestamp = LocalDateTime.now();
        this.operation = operation;
        this.entityType = entityType;
        this.details = details;
    }

    public LocalDateTime getTimestamp() {
        return timestamp;
    }

    public OperationType getOperation() {
        return operation;
    }

    public String getEntityType() {
        return entityType;
    }

    public String getDetails() {
        return details;
    }

    @Override
    public String toString() {
        DateTimeFormatter formatter = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");
        return String.format("[%s] %-6s | %-10s | %s",
            timestamp.format(formatter),
            operation,
            entityType,
            details
        );
    }
}
