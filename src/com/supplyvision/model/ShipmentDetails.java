package com.supplyvision.model;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;

/**
 * Manages shipment timing and delivery tracking.
 * Products are only added to inventory after the shipment arrives.
 */
public class ShipmentDetails {
    private final LocalDateTime orderTime;
    private final int shipmentDurationDays;
    private final LocalDateTime expectedArrivalTime;
    private final String productId;
    private final String productName;
    private final int quantity;
    private final double sellingPrice;
    private boolean delivered;

    public ShipmentDetails(String productId, String productName, int quantity, double sellingPrice, int shipmentDurationDays) {
        this.productId = productId;
        this.productName = productName;
        this.quantity = quantity;
        this.sellingPrice = sellingPrice;
        this.orderTime = LocalDateTime.now();
        this.shipmentDurationDays = shipmentDurationDays;
        this.expectedArrivalTime = orderTime.plusDays(shipmentDurationDays);
        this.delivered = false;
    }

    // Constructor for loading from file
    public ShipmentDetails(String productId, String productName, int quantity, double sellingPrice,
                          LocalDateTime orderTime, int shipmentDurationDays, boolean delivered) {
        this.productId = productId;
        this.productName = productName;
        this.quantity = quantity;
        this.sellingPrice = sellingPrice;
        this.orderTime = orderTime;
        this.shipmentDurationDays = shipmentDurationDays;
        this.expectedArrivalTime = orderTime.plusDays(shipmentDurationDays);
        this.delivered = delivered;
    }

    /**
     * Checks if the shipment has arrived based on current time.
     * @return true if current time >= expected arrival time
     */
    public boolean hasArrived() {
        return LocalDateTime.now().isAfter(expectedArrivalTime) ||
               LocalDateTime.now().isEqual(expectedArrivalTime);
    }

    /**
     * Checks if the shipment can be delivered to inventory.
     * @return true if shipment has arrived and hasn't been delivered yet
     */
    public boolean canBeDelivered() {
        return hasArrived() && !delivered;
    }

    /**
     * Marks the shipment as delivered.
     */
    public void markAsDelivered() {
        this.delivered = true;
    }

    /**
     * Creates a Product from this shipment details.
     * Should only be called after verifying canBeDelivered() returns true.
     */
    public Product createProduct() {
        return new Product(productId, productName, sellingPrice, quantity);
    }

    /**
     * Gets the time remaining until arrival.
     * @return formatted string of time remaining, or "Arrived" if already arrived
     */
    public String getTimeRemaining() {
        if (hasArrived()) {
            return "Arrived";
        }

        LocalDateTime now = LocalDateTime.now();
        long hoursRemaining = java.time.Duration.between(now, expectedArrivalTime).toHours();
        long daysRemaining = hoursRemaining / 24;
        long remainingHours = hoursRemaining % 24;

        if (daysRemaining > 0) {
            return daysRemaining + " day" + (daysRemaining != 1 ? "s" : "") +
                   (remainingHours > 0 ? " " + remainingHours + "h" : "");
        } else {
            return remainingHours + " hour" + (remainingHours != 1 ? "s" : "");
        }
    }

    // Getters
    public LocalDateTime getOrderTime() {
        return orderTime;
    }

    public int getShipmentDurationDays() {
        return shipmentDurationDays;
    }

    public LocalDateTime getExpectedArrivalTime() {
        return expectedArrivalTime;
    }

    public String getProductId() {
        return productId;
    }

    public String getProductName() {
        return productName;
    }

    public int getQuantity() {
        return quantity;
    }

    public double getSellingPrice() {
        return sellingPrice;
    }

    public boolean isDelivered() {
        return delivered;
    }

    @Override
    public String toString() {
        DateTimeFormatter formatter = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");
        return String.format("Shipment[%s] %s (x%d) | Ordered: %s | ETA: %s | Status: %s",
            productId,
            productName,
            quantity,
            orderTime.format(formatter),
            expectedArrivalTime.format(formatter),
            delivered ? "Delivered" : (hasArrived() ? "Ready for delivery" : "In transit - " + getTimeRemaining())
        );
    }
}
