package com.supplyvision.service;

import com.supplyvision.model.LogEntry;
import com.supplyvision.model.Product;
import com.supplyvision.model.ShipmentDetails;
import com.supplyvision.model.Supplier;

import java.util.*;

public class InventoryManager {

    private HashMap<String, Product> inventory;
    private ArrayList<LogEntry> historyLogs;
    private HashMap<String, Supplier> suppliers;
    private ArrayList<ShipmentDetails> pendingShipments;

    public InventoryManager(HashMap<String, Product> inventory, ArrayList<LogEntry> historyLogs,
                           HashMap<String, Supplier> suppliers, ArrayList<ShipmentDetails> pendingShipments) {
        this.inventory = (inventory != null) ? inventory : new HashMap<>();
        this.historyLogs = (historyLogs != null) ? historyLogs : new ArrayList<>();
        this.suppliers = (suppliers != null) ? suppliers : new HashMap<>();
        this.pendingShipments = (pendingShipments != null) ? pendingShipments : new ArrayList<>();
    }

    public boolean addProduct(Product product) {
        if (inventory.containsKey(product.getId())) {
            return false; // Product with this ID already exists
        }
        inventory.put(product.getId(), product);
        historyLogs.add(new LogEntry(LogEntry.OperationType.CREATE, "Product", "Manually added '" + product.getName() + "' (ID: " + product.getId() + ")"));
        return true;
    }

    public void addOrUpdateInventoryFromOrder(Product product, int quantity) {
        if (inventory.containsKey(product.getId())) {
            Product existingProduct = inventory.get(product.getId());
            existingProduct.setQuantity(existingProduct.getQuantity() + quantity);
            historyLogs.add(new LogEntry(LogEntry.OperationType.ORDER, "Inventory", "Ordered " + quantity + " units of '" + product.getName() + "'. New stock: " + existingProduct.getQuantity()));
        } else {
            inventory.put(product.getId(), product);
            historyLogs.add(new LogEntry(LogEntry.OperationType.CREATE, "Product", "New product '" + product.getName() + "' (ID: " + product.getId() + ") added from order."));
        }
    }

    public int sellProduct(String productId, int quantity) {
        Product product = inventory.get(productId);
        if (product == null) {
            return -1; // Product not found
        }
        if (product.getQuantity() < quantity) {
            return 0; // Not enough stock
        }
        product.setQuantity(product.getQuantity() - quantity);
        historyLogs.add(new LogEntry(LogEntry.OperationType.SELL, "Product", "Sold " + quantity + " units of '" + product.getName() + "' (ID: " + productId + ")"));
        return 1; // Success
    }

    public Product findProductById(String id) {
        return inventory.get(id);
    }

    public boolean deleteProduct(String id) {
        Product product = inventory.remove(id);
        if (product != null) {
            historyLogs.add(new LogEntry(LogEntry.OperationType.DELETE, "Product", "Deleted '" + product.getName() + "' (ID: " + id + ")"));
            return true;
        }
        return false;
    }

    public boolean updateProductPrice(String id, double newPrice) {
        Product product = findProductById(id);
        if (product == null) {
            return false;
        }
        double oldPrice = product.getPrice();
        product.setPrice(newPrice);
        historyLogs.add(new LogEntry(LogEntry.OperationType.UPDATE, "Product", "Price for '" + product.getName() + "' changed from $" + oldPrice + " to $" + newPrice));
        return true;
    }

    public boolean updateProductQuantity(String id, int newQuantity) {
        Product product = findProductById(id);
        if (product == null) {
            return false;
        }
        int oldQuantity = product.getQuantity();
        product.setQuantity(newQuantity);
        historyLogs.add(new LogEntry(LogEntry.OperationType.UPDATE, "Product", "Quantity for '" + product.getName() + "' changed from " + oldQuantity + " to " + newQuantity));
        return true;
    }

    public boolean addSupplier(Supplier supplier) {
        if (suppliers.containsKey(supplier.getName())) {
            return false; // Supplier already exists
        }
        suppliers.put(supplier.getName(), supplier);
        historyLogs.add(new LogEntry(LogEntry.OperationType.CREATE, "Supplier", "New supplier created: '" + supplier.getName() + "'"));
        return true;
    }

    public Supplier findSupplierByName(String name) {
        return suppliers.get(name);
    }

    public boolean deleteSupplier(String name) {
        Supplier supplier = suppliers.remove(name);
        if (supplier != null) {
            historyLogs.add(new LogEntry(LogEntry.OperationType.DELETE, "Supplier", "Deleted supplier '" + name + "' with " + supplier.getProductCatalog().size() + " catalog products"));
            return true;
        }
        return false;
    }

    public Collection<Supplier> getSuppliers() {
        return suppliers.values();
    }

    public List<Product> getSortedProductsByPrice() {
        List<Product> productList = new ArrayList<>(inventory.values());
        productList.sort(Comparator.comparingDouble(Product::getPrice));
        return productList;
    }
    
    public boolean isInventoryEmpty() {
        return inventory.isEmpty();
    }

    public HashMap<String, Product> getInventory() {
        return inventory;
    }

    public ArrayList<LogEntry> getHistoryLogs() {
        return historyLogs;
    }

    public HashMap<String, Supplier> getSuppliersMap() {
        return suppliers;
    }

    /**
     * Creates a new shipment order. Product will be added to inventory after shipment arrives.
     * @param productId Product ID for inventory
     * @param productName Product name
     * @param quantity Quantity ordered
     * @param sellingPrice Price to sell at
     * @param shipmentDurationDays Days until shipment arrives
     */
    public void createShipment(String productId, String productName, int quantity, double sellingPrice, int shipmentDurationDays) {
        ShipmentDetails shipment = new ShipmentDetails(productId, productName, quantity, sellingPrice, shipmentDurationDays);
        pendingShipments.add(shipment);
        historyLogs.add(new LogEntry(LogEntry.OperationType.ORDER, "Shipment",
            "Ordered " + quantity + " units of '" + productName + "' (ID: " + productId + "). ETA: " + shipmentDurationDays + " days"));
    }

    /**
     * Processes all arrived shipments and adds them to inventory.
     * @return number of shipments delivered
     */
    public int processArrivedShipments() {
        int deliveredCount = 0;
        Iterator<ShipmentDetails> iterator = pendingShipments.iterator();

        while (iterator.hasNext()) {
            ShipmentDetails shipment = iterator.next();

            if (shipment.canBeDelivered()) {
                // Add to inventory or update existing product
                Product product = shipment.createProduct();

                if (inventory.containsKey(product.getId())) {
                    // Update existing product quantity
                    Product existingProduct = inventory.get(product.getId());
                    existingProduct.setQuantity(existingProduct.getQuantity() + product.getQuantity());
                    historyLogs.add(new LogEntry(LogEntry.OperationType.UPDATE, "Inventory",
                        "Shipment delivered: " + product.getQuantity() + " units of '" + product.getName() +
                        "' added to existing stock. New total: " + existingProduct.getQuantity()));
                } else {
                    // Add as new product
                    inventory.put(product.getId(), product);
                    historyLogs.add(new LogEntry(LogEntry.OperationType.CREATE, "Product",
                        "Shipment delivered: New product '" + product.getName() + "' (ID: " + product.getId() +
                        ") added with " + product.getQuantity() + " units"));
                }

                shipment.markAsDelivered();
                iterator.remove();
                deliveredCount++;
            }
        }

        return deliveredCount;
    }

    /**
     * Gets all pending shipments (including those not yet arrived).
     */
    public ArrayList<ShipmentDetails> getPendingShipments() {
        return pendingShipments;
    }

    /**
     * Gets only shipments that haven't arrived yet.
     */
    public List<ShipmentDetails> getInTransitShipments() {
        List<ShipmentDetails> inTransit = new ArrayList<>();
        for (ShipmentDetails shipment : pendingShipments) {
            if (!shipment.hasArrived()) {
                inTransit.add(shipment);
            }
        }
        return inTransit;
    }

    /**
     * Gets shipments that have arrived but not yet delivered to inventory.
     */
    public List<ShipmentDetails> getArrivedShipments() {
        List<ShipmentDetails> arrived = new ArrayList<>();
        for (ShipmentDetails shipment : pendingShipments) {
            if (shipment.canBeDelivered()) {
                arrived.add(shipment);
            }
        }
        return arrived;
    }
}
