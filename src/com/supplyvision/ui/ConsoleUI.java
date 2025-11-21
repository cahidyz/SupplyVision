package com.supplyvision.ui;

import com.supplyvision.model.Product;
import com.supplyvision.model.Supplier;
import com.supplyvision.model.SupplierProduct;
import com.supplyvision.service.InventoryManager;

import java.util.ArrayList;
import java.util.Collection;
import java.util.List;
import java.util.Scanner;

public class ConsoleUI {

    private final InventoryManager inventoryManager;
    private final Scanner scanner;

    public ConsoleUI(InventoryManager inventoryManager) {
        this.inventoryManager = inventoryManager;
        this.scanner = new Scanner(System.in);
    }

    public void run() {
        while (true) {
            printMenu();
            int choice = getIntegerInput(false);
            scanner.nextLine(); // Consume newline

            switch (choice) {
                case 1:
                    doAddProduct();
                    break;
                case 2:
                    doSellProduct();
                    break;
                case 3:
                    doManageInventory();
                    break;
                case 4:
                    doSupplierConfiguration();
                    break;
                case 5:
                    doPlaceOrder();
                    break;
                case 6:
                    System.out.println("Exiting application.");
                    scanner.close();
                    return; // Exit the loop and method
                default:
                    System.out.println("Invalid choice. Please try again.");
            }
            System.out.println("\nPress Enter to continue...");
            scanner.nextLine();
        }
    }

    private void printMenu() {
        System.out.println("\n===== Supply Chain Management System =====");
        System.out.println("1. Add Product Manually");
        System.out.println("2. Sell Product");
        System.out.println("3. Manage Inventory");
        System.out.println("4. Supplier Configuration");
        System.out.println("5. Place Order");
        System.out.println("6. Exit (Data will be saved automatically)");
        System.out.print("Enter your choice: ");
    }

    private void doSupplierConfiguration() {
        while (true) {
            System.out.println("\n--- Supplier Configuration ---");
            System.out.println("1. Create New Supplier");
            System.out.println("2. Add Product to Supplier's Catalog");
            System.out.println("3. View All Suppliers and Catalogs");
            System.out.println("4. Return to Main Menu");
            System.out.print("Enter choice: ");
            int choice = getIntegerInput(false);
            scanner.nextLine();

            switch (choice) {
                case 1:
                    doCreateSupplier();
                    break;
                case 2:
                    doAddProductToSupplier();
                    break;
                case 3:
                    doViewSuppliers();
                    break;
                case 4:
                    return;
                default:
                    System.out.println("Invalid choice.");
            }
        }
    }

    private void doCreateSupplier() {
        System.out.print("Enter new supplier name: ");
        String name = scanner.nextLine();
        if (name.trim().isEmpty()) {
            System.out.println("Supplier name cannot be empty.");
            return;
        }
        if (inventoryManager.findSupplierByName(name) != null) {
            System.out.println("Error: Supplier with this name already exists.");
            return;
        }
        inventoryManager.addSupplier(new Supplier(name));
        System.out.println("Supplier '" + name + "' created successfully.");
    }

    private void doAddProductToSupplier() {
        Supplier supplier = selectSupplier();
        if (supplier == null) return;

        System.out.println("\nAdding product to " + supplier.getName() + "'s catalog.");
        System.out.print("Enter Product Name: ");
        String name = scanner.nextLine();
        System.out.print("Enter Cost Price: ");
        double cost = getDoubleInput(true);
        scanner.nextLine();
        System.out.print("Enter Shipment Duration (days): ");
        int days = getIntegerInput(true);
        scanner.nextLine();

        try {
            SupplierProduct newProduct = new SupplierProduct(name, cost, days);
            supplier.addProductToCatalog(newProduct);
            System.out.println("Product '" + name + "' added to " + supplier.getName() + "'s catalog.");
        } catch (IllegalArgumentException e) {
            System.out.println("Error: " + e.getMessage());
        }
    }

    private void doViewSuppliers() {
        Collection<Supplier> suppliers = inventoryManager.getSuppliers();
        if (suppliers.isEmpty()) {
            System.out.println("No suppliers configured yet.");
            return;
        }
        System.out.println("\n--- All Suppliers ---");
        for (Supplier s : suppliers) {
            System.out.println("Supplier: " + s.getName());
            List<SupplierProduct> catalog = s.getProductCatalog();
            if (catalog.isEmpty()) {
                System.out.println("  -> Catalog is empty.");
            } else {
                for (SupplierProduct sp : catalog) {
                    System.out.println("  -> " + sp);
                }
            }
        }
    }


    private void doPlaceOrder() {
        // 1. Select Supplier
        Supplier supplier = selectSupplier();
        if (supplier == null) return;

        // 2. Select Product from Supplier's Catalog
        SupplierProduct selectedSp = selectSupplierProduct(supplier);
        if (selectedSp == null) return;

        // 3. Get Quantity
        System.out.print("Enter quantity to order: ");
        int quantity = getIntegerInput(true);
        scanner.nextLine();
        if (quantity <= 0) {
            System.out.println("Order quantity must be positive.");
            return;
        }

        // 4. Get Inventory ID and check if product exists
        System.out.print("Enter Inventory ID for '" + selectedSp.getName() + "': ");
        String inventoryId = scanner.nextLine();
        Product existingProduct = inventoryManager.findProductById(inventoryId);

        if (existingProduct != null) {
            // Product exists, just update quantity
            inventoryManager.addOrUpdateInventoryFromOrder(existingProduct, quantity);
            System.out.println("Order placed. Updated stock for existing product ID " + inventoryId);
        } else {
            // New product, need to set selling price
            System.out.println("This is a new product for the main inventory.");
            System.out.printf("The cost price from %s is $%.2f.%n", supplier.getName(), selectedSp.getCostPrice());
            System.out.print("Please set the selling price: ");
            double sellingPrice = getDoubleInput(true);
            scanner.nextLine();

            try {
                Product newInventoryProduct = new Product(inventoryId, selectedSp.getName(), sellingPrice, quantity);
                inventoryManager.addOrUpdateInventoryFromOrder(newInventoryProduct, quantity);
                System.out.println("Order placed. New product " + newInventoryProduct.getName() + " added to inventory.");
            } catch (IllegalArgumentException e) {
                System.out.println("Error creating product: " + e.getMessage());
            }
        }
    }

    private Supplier selectSupplier() {
        Collection<Supplier> suppliers = inventoryManager.getSuppliers();
        if (suppliers.isEmpty()) {
            System.out.println("No suppliers configured. Please add a supplier first.");
            return null;
        }

        System.out.println("\nPlease select a supplier:");
        List<Supplier> supplierList = new ArrayList<>(suppliers);
        for (int i = 0; i < supplierList.size(); i++) {
            System.out.printf("%d. %s%n", i + 1, supplierList.get(i).getName());
        }

        System.out.print("Enter supplier number: ");
        int choice = getIntegerInput(false);
        scanner.nextLine();

        if (choice > 0 && choice <= supplierList.size()) {
            return supplierList.get(choice - 1);
        } else {
            System.out.println("Invalid selection.");
            return null;
        }
    }

    private SupplierProduct selectSupplierProduct(Supplier supplier) {
        List<SupplierProduct> catalog = supplier.getProductCatalog();
        if (catalog.isEmpty()) {
            System.out.println("This supplier's catalog is empty.");
            return null;
        }

        System.out.println("\nProducts from " + supplier.getName() + ":");
        for (int i = 0; i < catalog.size(); i++) {
            System.out.printf("%d. %s%n", i + 1, catalog.get(i));
        }

        System.out.print("Select a product to order: ");
        int choice = getIntegerInput(false);
        scanner.nextLine();

        if (choice > 0 && choice <= catalog.size()) {
            return catalog.get(choice - 1);
        } else {
            System.out.println("Invalid selection.");
            return null;
        }
    }


    // --- Existing Methods (some might need slight changes) ---

    private void doAddProduct() {
        try {
            System.out.print("Enter Product ID: ");
            String id = scanner.nextLine();

            if (inventoryManager.findProductById(id) != null) {
                System.out.println("Error: Product with this ID already exists.");
                return;
            }

            System.out.print("Enter Product Name: ");
            String name = scanner.nextLine();

            System.out.print("Enter Product Selling Price: ");
            double price = getDoubleInput(true);
            scanner.nextLine();

            System.out.print("Enter Product Quantity: ");
            int qty = getIntegerInput(true);
            scanner.nextLine();

            Product product = new Product(id, name, price, qty);
            if (inventoryManager.addProduct(product)) {
                System.out.println("Product added successfully.");
            }
        } catch (IllegalArgumentException e) {
            System.out.println("Error: " + e.getMessage());
        }
    }

    private void doSellProduct() {
        System.out.print("Enter Product ID to sell: ");
        String id = scanner.nextLine();

        Product product = inventoryManager.findProductById(id);
        if (product == null) {
            System.out.println("Error: Product not found.");
            return;
        }

        System.out.print("Enter quantity to sell: ");
        int qtyToSell = getIntegerInput(true);
        scanner.nextLine();

        if (qtyToSell <= 0) {
            System.out.println("Error: Quantity must be positive and greater than zero.");
            return;
        }

        int result = inventoryManager.sellProduct(id, qtyToSell);
        if (result == 1) {
            System.out.println("Product sold successfully.");
        } else if (result == 0) {
            System.out.println("Error: Not enough stock. Available: " + product.getQuantity());
        }
    }

    private void doManageInventory() {
        if (inventoryManager.isInventoryEmpty()) {
            System.out.println("Inventory is empty.");
            return;
        }

        List<Product> productList = inventoryManager.getSortedProductsByPrice();
        System.out.println("\n--- Sorted Inventory (by Price) ---");
        for (Product product : productList) {
            System.out.println(product);
        }
        System.out.println("-------------------------------------");

        // Sub-menu loop
        while (true) {
            System.out.print("\nInventory Management: [U]pdate Product | [D]elete Product | [R]eturn to Main Menu\nEnter choice: ");
            String choice = scanner.nextLine().toUpperCase();
            switch (choice) {
                case "U":
                    doUpdateProduct();
                    return; // Return to main menu to see updated list
                case "D":
                    doDeleteProduct();
                    return; // Return to main menu to see updated list
                case "R":
                    return;
                default:
                    System.out.println("Invalid choice. Please try again.");
            }
        }
    }

    private void doUpdateProduct() {
        System.out.print("Enter the ID of the product to update: ");
        String id = scanner.nextLine();
        Product product = inventoryManager.findProductById(id);

        if (product == null) {
            System.out.println("Error: Product not found.");
            return;
        }

        System.out.print("Update [P]rice, [Q]uantity, or [B]oth? ");
        String choice = scanner.nextLine().toUpperCase();

        try {
            if (choice.equals("P") || choice.equals("B")) {
                System.out.print("Enter new price for " + product.getName() + ": ");
                double newPrice = getDoubleInput(true);
                scanner.nextLine(); // consume newline
                inventoryManager.updateProductPrice(id, newPrice);
                System.out.println("Price updated successfully.");
            }

            if (choice.equals("Q") || choice.equals("B")) {
                System.out.print("Enter new quantity for " + product.getName() + ": ");
                int newQuantity = getIntegerInput(true);
                scanner.nextLine(); // consume newline
                inventoryManager.updateProductQuantity(id, newQuantity);
                System.out.println("Quantity updated successfully.");
            }
        } catch (IllegalArgumentException e) {
            System.out.println("Update failed: " + e.getMessage());
        }
    }

    private void doDeleteProduct() {
        System.out.print("Enter the ID of the product to delete: ");
        String id = scanner.nextLine();
        Product product = inventoryManager.findProductById(id);

        if (product == null) {
            System.out.println("Error: Product not found.");
            return;
        }

        System.out.print("Are you sure you want to permanently delete '" + product.getName() + "'? (y/n): ");
        String confirmation = scanner.nextLine().toLowerCase();

        if (confirmation.equals("y")) {
            if (inventoryManager.deleteProduct(id)) {
                System.out.println("Product deleted successfully.");
            } else {
                System.out.println("Error: Deletion failed.");
            }
        } else {
            System.out.println("Deletion cancelled.");
        }
    }

    private int getIntegerInput(boolean nonNegative) {
        int value;
        while (true) {
            while (!scanner.hasNextInt()) {
                System.out.print("Invalid input. Please enter a whole number: ");
                scanner.next(); // discard invalid input
            }
            value = scanner.nextInt();
            if (!nonNegative || value >= 0) {
                return value;
            } else {
                System.out.print("Invalid input. Please enter a non-negative number: ");
            }
        }
    }

    private double getDoubleInput(boolean nonNegative) {
        double value;
        while (true) {
            while (!scanner.hasNextDouble()) {
                System.out.print("Invalid input. Please enter a number: ");
                scanner.next(); // discard invalid input
            }
            value = scanner.nextDouble();
            if (!nonNegative || value >= 0) {
                return value;
            } else {
                System.out.print("Invalid input. Please enter a non-negative number: ");
            }
        }
    }
}
