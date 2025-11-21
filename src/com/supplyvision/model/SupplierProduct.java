package com.supplyvision.model;

public class SupplierProduct {
    private String name;
    private double costPrice;
    private int shipmentDurationDays;

    public SupplierProduct(String name, double costPrice, int shipmentDurationDays) {
        if (costPrice < 0) {
            throw new IllegalArgumentException("Cost price cannot be negative.");
        }
        if (shipmentDurationDays < 0) {
            throw new IllegalArgumentException("Shipment duration cannot be negative.");
        }
        this.name = name;
        this.costPrice = costPrice;
        this.shipmentDurationDays = shipmentDurationDays;
    }

    public String getName() {
        return name;
    }

    public void setName(String name) {
        this.name = name;
    }

    public double getCostPrice() {
        return costPrice;
    }

    public void setCostPrice(double costPrice) {
        if (costPrice < 0) {
            throw new IllegalArgumentException("Cost price cannot be negative.");
        }
        this.costPrice = costPrice;
    }

    public int getShipmentDurationDays() {
        return shipmentDurationDays;
    }

    public void setShipmentDurationDays(int shipmentDurationDays) {
        if (shipmentDurationDays < 0) {
            throw new IllegalArgumentException("Shipment duration cannot be negative.");
        }
        this.shipmentDurationDays = shipmentDurationDays;
    }

    @Override
    public String toString() {
        return String.format("Product: %-20s | Cost: $%-10.2f | Shipment: %d days", name, costPrice, shipmentDurationDays);
    }
}
