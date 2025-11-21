package com.supplyvision.service;

import com.supplyvision.model.LogEntry;
import com.supplyvision.model.Product;
import com.supplyvision.model.ShipmentDetails;
import com.supplyvision.model.Supplier;
import com.supplyvision.model.SupplierProduct;

import java.io.*;
import java.nio.charset.StandardCharsets;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.HashMap;

public class DataManager {

    private static final String DATA_FILE = "data.txt";

    public static class AppData {
        public HashMap<String, Product> inventory;
        public ArrayList<LogEntry> historyLogs;
        public HashMap<String, Supplier> suppliers;
        public ArrayList<ShipmentDetails> pendingShipments;
    }

    public static AppData loadData() {
        AppData data = new AppData();
        data.inventory = new HashMap<>();
        data.historyLogs = new ArrayList<>();
        data.suppliers = new HashMap<>();
        data.pendingShipments = new ArrayList<>();
        File file = new File(DATA_FILE);
        if (!file.exists()) return data;

        try (BufferedReader reader = new BufferedReader(new InputStreamReader(new FileInputStream(file), StandardCharsets.UTF_8))) {
            String line;
            String mode = "";
            Supplier currentSupplier = null;

            while ((line = reader.readLine()) != null) {
                line = line.trim();
                if (line.startsWith("[") && line.endsWith("]")) {
                    mode = line;
                    if (line.equals("[END_SUPPLIER]")) currentSupplier = null;
                    continue;
                }
                if (line.isEmpty()) continue;

                switch (mode) {
                    case "[INVENTORY]":
                        String[] invParts = line.split(";", 4);
                        if (invParts.length == 4) {
                            Product p = new Product(invParts[0], invParts[1], Double.parseDouble(invParts[3]), Integer.parseInt(invParts[2]));
                            data.inventory.put(p.getId(), p);
                        }
                        break;
                    case "[SUPPLIERS]":
                        if (currentSupplier == null) {
                            currentSupplier = new Supplier(line);
                            data.suppliers.put(line, currentSupplier);
                        }
                        break;
                    case "[SUPPLIER_CATALOG]":
                        if (currentSupplier != null) {
                            String[] catParts = line.split(";", 3);
                            if (catParts.length == 3) {
                                currentSupplier.addProductToCatalog(new SupplierProduct(catParts[0], Double.parseDouble(catParts[1]), Integer.parseInt(catParts[2])));
                            }
                        }
                        break;
                    case "[HISTORY]":
                        String[] logParts = line.split(";", 4);
                        if (logParts.length == 4) {
                            // Note: Re-creating LogEntry from file; timestamp will be parse time, not original.
                            // For true persistence, timestamp would also need to be saved/parsed.
                            data.historyLogs.add(new LogEntry(LogEntry.OperationType.valueOf(logParts[1]), logParts[2], logParts[3]));
                        }
                        break;
                    case "[SHIPMENTS]":
                        String[] shipParts = line.split(";", 7);
                        if (shipParts.length == 7) {
                            // Format: productId;productName;quantity;sellingPrice;orderTime;shipmentDurationDays;delivered
                            String productId = shipParts[0];
                            String productName = shipParts[1];
                            int quantity = Integer.parseInt(shipParts[2]);
                            double sellingPrice = Double.parseDouble(shipParts[3]);
                            LocalDateTime orderTime = LocalDateTime.parse(shipParts[4]);
                            int shipmentDurationDays = Integer.parseInt(shipParts[5]);
                            boolean delivered = Boolean.parseBoolean(shipParts[6]);

                            ShipmentDetails shipment = new ShipmentDetails(productId, productName, quantity, sellingPrice,
                                orderTime, shipmentDurationDays, delivered);
                            data.pendingShipments.add(shipment);
                        }
                        break;
                }
            }
        } catch (Exception e) {
            System.err.println("Error loading data file. Starting fresh. Error: " + e.getMessage());
            return new AppData(); // Return fresh data on error
        }
        return data;
    }

    public static void saveData(AppData data) {
        System.out.println("\n=== DataManager: Writing to " + DATA_FILE + " ===");
        try (PrintWriter writer = new PrintWriter(new OutputStreamWriter(new FileOutputStream(DATA_FILE), StandardCharsets.UTF_8))) {

            writer.println("[INVENTORY]");
            int productCount = 0;
            for (Product product : data.inventory.values()) {
                writer.printf("%s;%s;%d;%f%n", product.getId(), product.getName(), product.getQuantity(), product.getPrice());
                productCount++;
            }
            System.out.println("Wrote " + productCount + " products");

            writer.println("[SUPPLIERS]");
            int supplierCount = 0;
            int catalogItemCount = 0;
            for (Supplier supplier : data.suppliers.values()) {
                writer.println(supplier.getName());
                writer.println("[SUPPLIER_CATALOG]");
                System.out.println("Writing supplier: " + supplier.getName());
                for (SupplierProduct sp : supplier.getProductCatalog()) {
                    writer.printf("%s;%f;%d%n", sp.getName(), sp.getCostPrice(), sp.getShipmentDurationDays());
                    catalogItemCount++;
                    System.out.println("  - Catalog item: " + sp.getName());
                }
                writer.println("[END_SUPPLIER]");
                supplierCount++;
            }
            System.out.println("Wrote " + supplierCount + " suppliers with " + catalogItemCount + " total catalog items");

            writer.println("[HISTORY]");
            int historyCount = 0;
            for (LogEntry log : data.historyLogs) {
                writer.printf("%s;%s;%s;%s%n", log.getTimestamp(), log.getOperation(), log.getEntityType(), log.getDetails());
                historyCount++;
            }
            System.out.println("Wrote " + historyCount + " history log entries");

            writer.println("[SHIPMENTS]");
            int shipmentCount = 0;
            for (ShipmentDetails shipment : data.pendingShipments) {
                // Format: productId;productName;quantity;sellingPrice;orderTime;shipmentDurationDays;delivered
                writer.printf("%s;%s;%d;%f;%s;%d;%b%n",
                    shipment.getProductId(),
                    shipment.getProductName(),
                    shipment.getQuantity(),
                    shipment.getSellingPrice(),
                    shipment.getOrderTime(),
                    shipment.getShipmentDurationDays(),
                    shipment.isDelivered());
                shipmentCount++;
                System.out.println("Writing shipment: " + shipment.getProductName() + " - " +
                    (shipment.hasArrived() ? "Arrived" : "In transit"));
            }
            System.out.println("Wrote " + shipmentCount + " pending shipments");

            writer.flush();
            System.out.println("File write completed successfully");

        } catch (IOException e) {
            System.err.println("Failed to save data: " + e.getMessage());
            e.printStackTrace();
        }
    }
}
