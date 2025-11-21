package com.supplyvision.gui;

import com.supplyvision.model.LogEntry;
import javafx.beans.property.*;

import java.time.format.DateTimeFormatter;

/**
 * View model class that wraps a LogEntry for display in JavaFX TableView.
 * Provides JavaFX properties for data binding.
 */
public class HistoryLogView {
    private static final DateTimeFormatter FORMATTER = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");

    private final StringProperty timestamp;
    private final StringProperty operation;
    private final StringProperty entityType;
    private final StringProperty details;
    private final LogEntry logEntry;

    public HistoryLogView(LogEntry logEntry) {
        this.logEntry = logEntry;
        this.timestamp = new SimpleStringProperty(logEntry.getTimestamp().format(FORMATTER));
        this.operation = new SimpleStringProperty(logEntry.getOperation().toString());
        this.entityType = new SimpleStringProperty(logEntry.getEntityType());
        this.details = new SimpleStringProperty(logEntry.getDetails());
    }

    // Property getters (required for PropertyValueFactory)
    public StringProperty timestampProperty() {
        return timestamp;
    }

    public StringProperty operationProperty() {
        return operation;
    }

    public StringProperty entityTypeProperty() {
        return entityType;
    }

    public StringProperty detailsProperty() {
        return details;
    }

    // Value getters (required for PropertyValueFactory)
    public String getTimestamp() {
        return timestamp.get();
    }

    public String getOperation() {
        return operation.get();
    }

    public String getEntityType() {
        return entityType.get();
    }

    public String getDetails() {
        return details.get();
    }

    // Get the underlying log entry
    public LogEntry getLogEntry() {
        return logEntry;
    }
}