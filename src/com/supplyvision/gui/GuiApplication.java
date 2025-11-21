package com.supplyvision.gui;

import com.supplyvision.model.LogEntry;
import com.supplyvision.model.Product;
import com.supplyvision.model.Supplier;
import com.supplyvision.model.SupplierProduct;
import com.supplyvision.service.DataManager;
import com.supplyvision.service.InventoryManager;
import javafx.application.Application;
import javafx.beans.binding.Bindings;
import javafx.beans.property.*;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Node;
import javafx.scene.Scene;
import javafx.scene.control.*;
import javafx.scene.control.cell.PropertyValueFactory;
import javafx.scene.effect.DropShadow;
import javafx.scene.input.KeyCode;
import javafx.scene.image.Image;
import javafx.scene.layout.*;
import javafx.scene.paint.Color;
import javafx.scene.text.Font;
import javafx.scene.text.FontWeight;
import javafx.stage.Stage;
import javafx.stage.StageStyle;

import java.io.File;
import java.io.IOException;
import java.io.PrintWriter;
import java.io.BufferedReader;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.InputStreamReader;
import java.io.OutputStreamWriter;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Optional;
import java.util.stream.Collectors;
import java.util.List;

public class GuiApplication extends Application {

    private static final String CSS_STYLES = """
        .root { -fx-focus-color: transparent; -fx-faint-focus-color: transparent; }
        .sidebar { -fx-background-color: #2D3447; }
        .sidebar-label { -fx-text-fill: #A0A8B9; -fx-font-weight: bold; -fx-padding: 10px 20px; }
        .sidebar-button { -fx-background-color: transparent; -fx-text-fill: #E0E5F0; -fx-font-size: 14px; -fx-border-width: 0; -fx-alignment: center-left; }
        .sidebar-button:hover { -fx-background-color: #3C4459; }
        .content-area { -fx-background-color: #F4F4F4; }
        .header { -fx-background-color: #FFFFFF; }
        .card { -fx-background-color: white; -fx-background-radius: 8; }
        .table-view { -fx-background-color: white; -fx-border-color: #E0E0E0; -fx-border-radius: 4; }
        .table-view .column-header-background { -fx-background-color: #FFFFFF; }
        .table-view .column-header, .table-view .filler { -fx-background-color: transparent; -fx-size: 45; -fx-border-color: transparent transparent #E0E0E0 transparent; -fx-font-weight: bold; }
        .table-row-cell { -fx-padding: 12px; -fx-border-color: transparent transparent #E0E0E0 transparent; -fx-border-width: 1; }
        .list-view { -fx-background-color: white; }
        .list-cell:filled:selected, .list-cell:filled:selected:hover { -fx-background-color: #4A90E2; -fx-text-fill: white; }
        .button-green { -fx-background-color: #28a745; -fx-text-fill: white; -fx-font-weight: bold; }
        .button-blue { -fx-background-color: #4A90E2; -fx-text-fill: white; -fx-font-weight: bold; }
        """;

    private InventoryManager inventoryManager;
    private final Label pageTitleLabel = new Label();
    private final StackPane contentArea = new StackPane();

    @Override
    public void start(Stage primaryStage) {
        // IMPORTANT: Check if stage style is already set (should be DECORATED by default)
        System.out.println("\n=== WINDOW CONFIGURATION DEBUG ===");
        System.out.println("Stage style at start: " + primaryStage.getStyle());

        // If it's not decorated, we have a problem
        if (primaryStage.getStyle() != StageStyle.DECORATED) {
            System.err.println("WARNING: Stage is NOT decorated! Style is: " + primaryStage.getStyle());
            System.err.println("This may prevent window controls from showing.");
        }

        DataManager.AppData appData = DataManager.loadData();
        this.inventoryManager = new InventoryManager(appData.inventory, appData.historyLogs, appData.suppliers, appData.pendingShipments);

        System.out.println("\n=== GUI Application Starting ===");
        System.out.println("Inventory Manager has " + inventoryManager.getInventory().size() + " products");
        inventoryManager.getInventory().values().forEach(p ->
            System.out.println("  - " + p.getName() + " (ID: " + p.getId() + ")")
        );

        // Create root layout - NO fixed sizes
        BorderPane root = new BorderPane();
        root.getStyleClass().add("root");

        // Sidebar
        Node sidebar = createSidebar();
        root.setLeft(sidebar);

        // Center area
        BorderPane centerPane = new BorderPane();
        centerPane.setTop(createHeader());
        contentArea.getStyleClass().add("content-area");
        centerPane.setCenter(contentArea);
        root.setCenter(centerPane);

        // Load initial view
        switchView("Current Inventory", createInventoryView());

        // Create scene WITHOUT fixed size - let it be flexible
        Scene scene = new Scene(root);
        scene.getStylesheets().add("data:text/css," + CSS_STYLES);

        // Configure Stage - CLEAN setup
        primaryStage.setTitle("Supply Vision Dashboard");

        // Set application icon from resources
        try {
            Image appIcon = new Image(getClass().getResourceAsStream("/com/supplyvision/gui/resources/logo.png"));
            primaryStage.getIcons().add(appIcon);
        } catch (NullPointerException e) {
            System.err.println("Error: 'logo.png' not found in resources. Please add it to src/com/supplyvision/gui/resources/");
        } catch (Exception e) {
            System.err.println("An unexpected error occurred while loading the application icon: " + e.getMessage());
        }

        // Set initial size (not fixed, just initial)
        primaryStage.setWidth(1200);
        primaryStage.setHeight(800);

        // Set minimum size to prevent too small
        primaryStage.setMinWidth(900);
        primaryStage.setMinHeight(650);

        // EXPLICITLY enable resizing
        primaryStage.setResizable(true);

        // Set scene AFTER configuring stage
        primaryStage.setScene(scene);

        // Add keyboard shortcuts
        scene.setOnKeyPressed(event -> {
            if (event.getCode() == KeyCode.F11) {
                primaryStage.setFullScreen(!primaryStage.isFullScreen());
            } else if (event.getCode() == KeyCode.ESCAPE && primaryStage.isFullScreen()) {
                primaryStage.setFullScreen(false);
            }
        });

        // Add window close handler to save data
        primaryStage.setOnCloseRequest(event -> {
            System.out.println("\n=== WINDOW CLOSE REQUESTED - SAVING DATA ===");
            saveAllData();
        });

        // Debug output
        System.out.println("\n=== WINDOW SETUP COMPLETE ===");
        System.out.println("Resizable: " + primaryStage.isResizable());
        System.out.println("Stage Style: " + primaryStage.getStyle());
        System.out.println("Initial Size: " + primaryStage.getWidth() + "x" + primaryStage.getHeight());
        System.out.println("Min Size: " + primaryStage.getMinWidth() + "x" + primaryStage.getMinHeight());
        System.out.println("\nWindow controls (close, minimize, maximize) should be visible in the title bar.");
        System.out.println("Press F11 for fullscreen, ESC to exit fullscreen.");

        // Show window
        primaryStage.show();
    }

    private void saveAllData() {
        System.out.println("\n=== SAVING DATA ===");
        DataManager.AppData appData = new DataManager.AppData();
        appData.inventory = inventoryManager.getInventory();
        appData.historyLogs = inventoryManager.getHistoryLogs();
        appData.suppliers = inventoryManager.getSuppliersMap();
        appData.pendingShipments = inventoryManager.getPendingShipments();

        System.out.println("Saving " + appData.inventory.size() + " products");
        System.out.println("Saving " + appData.suppliers.size() + " suppliers");
        for (Supplier supplier : appData.suppliers.values()) {
            System.out.println("  - " + supplier.getName() + " with " + supplier.getProductCatalog().size() + " products in catalog");
        }
        System.out.println("Saving " + appData.pendingShipments.size() + " pending shipments");
        System.out.println("Saving " + appData.historyLogs.size() + " history logs");

        DataManager.saveData(appData);
        System.out.println("Data saved successfully to data.txt");
    }

    @Override
    public void stop() {
        System.out.println("\n=== APPLICATION STOP METHOD CALLED ===");
        saveAllData();
    }

    private Node createSidebar() {
        VBox sidebar = new VBox();
        sidebar.getStyleClass().add("sidebar");
        sidebar.setPrefWidth(220);
        sidebar.setPadding(new Insets(20, 0, 20, 0));

        Label title = new Label("SUPPLY VISION");
        title.setTextFill(Color.WHITE);
        title.setFont(Font.font("System", FontWeight.BOLD, 20));
        title.setPadding(new Insets(0, 0, 20, 0));
        title.setAlignment(Pos.CENTER);
        title.setMaxWidth(Double.MAX_VALUE);

        sidebar.getChildren().addAll(
            title,
            createSidebarLabel("Supply Chain"),
            createSidebarButton("📦  Current Inventory", () -> switchView("Current Inventory", createInventoryView())),
            createSidebarButton("🚛  Supplier Configuration", () -> switchView("Supplier Configuration", createSupplierView())),
            createSidebarButton("📬  Shipment Details", () -> switchView("Shipment Details", createShipmentDetailsView())),
            createSidebarButton("🛒  Place Order", () -> switchView("Place Order", createOrderView())),
            new Separator(javafx.geometry.Orientation.HORIZONTAL),
            createSidebarLabel("Product Operations"),
            createSidebarButton("➕  Manual Add", () -> switchView("Manual Add to Inventory", createManualAddView())),
            createSidebarButton("💲  Sell Product", () -> switchView("Sell Product", createSellProductView())),
            createSidebarButton("📜  History", () -> switchView("Operation History", createHistoryView()))
        );
        return sidebar;
    }

    private Button createSidebarButton(String text, Runnable action) {
        Button button = new Button(text);
        button.getStyleClass().add("sidebar-button");
        button.setPrefWidth(220);
        button.setPadding(new Insets(12, 20, 12, 20));
        button.setOnAction(e -> action.run());
        return button;
    }
    
    private Label createSidebarLabel(String text) {
        Label label = new Label(text);
        label.getStyleClass().add("sidebar-label");
        return label;
    }

    private Node createHeader() {
        HBox header = new HBox(20);
        header.getStyleClass().add("header");
        header.setPadding(new Insets(0, 20, 0, 20));
        header.setAlignment(Pos.CENTER_LEFT);
        header.setPrefHeight(60);

        pageTitleLabel.setFont(Font.font("System", FontWeight.BOLD, 24));
        Region spacer = new Region();
        HBox.setHgrow(spacer, Priority.ALWAYS);
        header.getChildren().addAll(pageTitleLabel, spacer);
        return header;
    }
    
    private void switchView(String title, Node view) {
        pageTitleLabel.setText(title);
        contentArea.getChildren().setAll(view);
    }

    private Node createCard(Node... content) {
        VBox card = new VBox(15);
        card.getStyleClass().add("card");
        card.setPadding(new Insets(30));
        card.setEffect(new DropShadow(10, Color.rgb(0, 0, 0, 0.08)));
        card.setMaxWidth(600);
        card.getChildren().addAll(content);
        
        VBox container = new VBox(card);
        container.setAlignment(Pos.CENTER);
        container.setPadding(new Insets(30));
        return container;
    }

    private Node createInventoryView() {
        System.out.println("\n=== Creating Inventory View ===");
        System.out.println("Inventory Manager has " + inventoryManager.getInventory().size() + " products");

        VBox outerContainer = new VBox(0);
        outerContainer.setStyle("-fx-background-color: #F4F4F4;");

        // Search bar at the top
        HBox searchBox = new HBox(10);
        searchBox.setPadding(new Insets(15, 20, 15, 20));
        searchBox.setAlignment(Pos.CENTER_LEFT);
        searchBox.setStyle("-fx-background-color: white; -fx-border-color: #E0E0E0; -fx-border-width: 0 0 1 0;");

        Label searchIcon = new Label("🔍");
        searchIcon.setFont(Font.font(16));

        TextField searchField = new TextField();
        searchField.setPromptText("Search products by name...");
        searchField.setPrefWidth(400);
        searchField.setStyle("-fx-font-size: 14; -fx-padding: 8;");
        HBox.setHgrow(searchField, Priority.ALWAYS);

        Label resultCount = new Label("");
        resultCount.setFont(Font.font(12));
        resultCount.setStyle("-fx-text-fill: #888;");

        searchBox.getChildren().addAll(searchIcon, searchField, resultCount);

        ScrollPane scrollPane = new ScrollPane();
        scrollPane.setFitToWidth(true);
        scrollPane.setFitToHeight(true);
        scrollPane.setVbarPolicy(ScrollPane.ScrollBarPolicy.AS_NEEDED);
        scrollPane.setHbarPolicy(ScrollPane.ScrollBarPolicy.NEVER);
        scrollPane.setStyle("-fx-background-color: #F4F4F4; -fx-background: #F4F4F4;");

        VBox mainContainer = new VBox(15);
        mainContainer.setPadding(new Insets(20));
        mainContainer.setStyle("-fx-background-color: #F4F4F4;");

        // Function to update the display based on search
        Runnable updateDisplay = () -> {
            mainContainer.getChildren().clear();
            String searchText = searchField.getText().toLowerCase().trim();

            List<Product> filteredProducts = inventoryManager.getInventory().values().stream()
                .filter(p -> searchText.isEmpty() || p.getName().toLowerCase().contains(searchText))
                .collect(Collectors.toList());

            if (inventoryManager.getInventory().isEmpty()) {
                VBox emptyCard = new VBox(15);
                emptyCard.setPadding(new Insets(40));
                emptyCard.setAlignment(Pos.CENTER);
                emptyCard.setStyle("-fx-background-color: white; -fx-border-color: #E0E0E0; -fx-border-width: 1px; -fx-border-radius: 4px; -fx-background-radius: 4px;");

                Label emptyLabel = new Label("📦 No Items in Stock");
                emptyLabel.setFont(Font.font("System", FontWeight.BOLD, 24));
                emptyLabel.setStyle("-fx-text-fill: #888;");

                Label hintLabel = new Label("Add products manually or place an order from a supplier");
                hintLabel.setFont(Font.font(14));
                hintLabel.setStyle("-fx-text-fill: #999;");

                emptyCard.getChildren().addAll(emptyLabel, hintLabel);
                mainContainer.getChildren().add(emptyCard);
                resultCount.setText("");
            } else if (filteredProducts.isEmpty()) {
                VBox noResultCard = new VBox(15);
                noResultCard.setPadding(new Insets(40));
                noResultCard.setAlignment(Pos.CENTER);
                noResultCard.setStyle("-fx-background-color: white; -fx-border-color: #E0E0E0; -fx-border-width: 1px; -fx-border-radius: 4px; -fx-background-radius: 4px;");

                Label noResultLabel = new Label("🔍 No products found");
                noResultLabel.setFont(Font.font("System", FontWeight.BOLD, 20));
                noResultLabel.setStyle("-fx-text-fill: #888;");

                Label hintLabel = new Label("Try a different search term");
                hintLabel.setFont(Font.font(14));
                hintLabel.setStyle("-fx-text-fill: #999;");

                noResultCard.getChildren().addAll(noResultLabel, hintLabel);
                mainContainer.getChildren().add(noResultCard);
                resultCount.setText("0 results");
            } else {
                // Create card for each filtered product
                int index = 1;
                for (Product product : filteredProducts) {
                    VBox productCard = createInventoryCard(index, product);
                    mainContainer.getChildren().add(productCard);
                    index++;
                }

                // Update result count
                if (searchText.isEmpty()) {
                    resultCount.setText(filteredProducts.size() + " products total");
                } else {
                    resultCount.setText(filteredProducts.size() + " result" + (filteredProducts.size() != 1 ? "s" : ""));
                }
            }
        };

        // Initial display
        updateDisplay.run();

        // Update display when search text changes
        searchField.textProperty().addListener((obs, oldVal, newVal) -> updateDisplay.run());

        scrollPane.setContent(mainContainer);
        outerContainer.getChildren().addAll(searchBox, scrollPane);
        VBox.setVgrow(scrollPane, Priority.ALWAYS);

        return outerContainer;
    }

    private VBox createInventoryCard(int index, Product product) {
        VBox card = new VBox(12);
        card.setPadding(new Insets(20));
        card.setStyle("-fx-background-color: white; -fx-border-color: #E0E0E0; -fx-border-width: 1px; -fx-border-radius: 4px; -fx-background-radius: 4px;");

        // Header with product name
        HBox header = new HBox(10);
        header.setAlignment(Pos.CENTER_LEFT);

        Label numberLabel = new Label("#" + index);
        numberLabel.setFont(Font.font("System", FontWeight.BOLD, 16));
        numberLabel.setStyle("-fx-text-fill: #4A90E2; -fx-min-width: 40;");

        Label nameLabel = new Label(product.getName());
        nameLabel.setFont(Font.font("System", FontWeight.BOLD, 18));
        nameLabel.setStyle("-fx-text-fill: #2D3447;");

        Region spacer = new Region();
        HBox.setHgrow(spacer, Priority.ALWAYS);

        Label idLabel = new Label("ID: " + product.getId());
        idLabel.setFont(Font.font("System", FontWeight.NORMAL, 12));
        idLabel.setStyle("-fx-text-fill: #666; -fx-padding: 5 10; -fx-background-color: #F0F0F0; -fx-background-radius: 3;");

        header.getChildren().addAll(numberLabel, nameLabel, spacer, idLabel);

        // Product details
        HBox detailsBox = new HBox(40);
        detailsBox.setPadding(new Insets(10, 0, 0, 50));

        VBox priceBox = new VBox(5);
        Label priceTitle = new Label("SELLING PRICE");
        priceTitle.setFont(Font.font("System", FontWeight.BOLD, 11));
        priceTitle.setStyle("-fx-text-fill: #888;");
        Label priceValue = new Label(String.format("$%.2f", product.getPrice()));
        priceValue.setFont(Font.font("System", FontWeight.BOLD, 20));
        priceValue.setStyle("-fx-text-fill: #28a745;");
        priceBox.getChildren().addAll(priceTitle, priceValue);

        VBox quantityBox = new VBox(5);
        Label qtyTitle = new Label("IN STOCK");
        qtyTitle.setFont(Font.font("System", FontWeight.BOLD, 11));
        qtyTitle.setStyle("-fx-text-fill: #888;");
        Label qtyValue = new Label(String.valueOf(product.getQuantity()) + " units");
        qtyValue.setFont(Font.font("System", FontWeight.BOLD, 20));

        // Color code quantity based on stock level
        if (product.getQuantity() == 0) {
            qtyValue.setStyle("-fx-text-fill: #dc3545;"); // Red for out of stock
        } else if (product.getQuantity() < 10) {
            qtyValue.setStyle("-fx-text-fill: #ffc107;"); // Yellow for low stock
        } else {
            qtyValue.setStyle("-fx-text-fill: #4A90E2;"); // Blue for good stock
        }
        quantityBox.getChildren().addAll(qtyTitle, qtyValue);

        detailsBox.getChildren().addAll(priceBox, quantityBox);

        // Action buttons
        HBox actionButtons = new HBox(10);
        actionButtons.setPadding(new Insets(15, 0, 0, 50));
        actionButtons.setAlignment(Pos.CENTER_LEFT);

        Button editButton = new Button("Edit");
        editButton.setStyle("-fx-background-color: #4A90E2; -fx-text-fill: white; -fx-font-weight: bold; -fx-padding: 8 20;");
        editButton.setCursor(javafx.scene.Cursor.HAND);
        editButton.setOnAction(e -> showEditProductDialog(product));

        Button deleteButton = new Button("Delete");
        deleteButton.setStyle("-fx-background-color: #dc3545; -fx-text-fill: white; -fx-font-weight: bold; -fx-padding: 8 20;");
        deleteButton.setCursor(javafx.scene.Cursor.HAND);
        deleteButton.setOnAction(e -> showDeleteProductDialog(product));

        actionButtons.getChildren().addAll(editButton, deleteButton);

        card.getChildren().addAll(header, new Separator(), detailsBox, actionButtons);
        return card;
    }

    private void showEditProductDialog(Product product) {
        Dialog<ButtonType> dialog = new Dialog<>();
        dialog.setTitle("Edit Product");
        dialog.setHeaderText("Edit product: " + product.getName());

        // Create form
        GridPane grid = new GridPane();
        grid.setHgap(10);
        grid.setVgap(10);
        grid.setPadding(new Insets(20));

        TextField nameField = new TextField(product.getName());
        TextField priceField = new TextField(String.valueOf(product.getPrice()));
        TextField quantityField = new TextField(String.valueOf(product.getQuantity()));

        grid.add(new Label("Product Name:"), 0, 0);
        grid.add(nameField, 1, 0);
        grid.add(new Label("Selling Price:"), 0, 1);
        grid.add(priceField, 1, 1);
        grid.add(new Label("Quantity:"), 0, 2);
        grid.add(quantityField, 1, 2);

        dialog.getDialogPane().setContent(grid);
        dialog.getDialogPane().getButtonTypes().addAll(ButtonType.OK, ButtonType.CANCEL);

        Optional<ButtonType> result = dialog.showAndWait();
        if (result.isPresent() && result.get() == ButtonType.OK) {
            try {
                String newName = nameField.getText().trim();
                double newPrice = Double.parseDouble(priceField.getText());
                int newQuantity = Integer.parseInt(quantityField.getText());

                if (newName.isEmpty() || newPrice < 0 || newQuantity < 0) {
                    showError("Invalid Input", "All fields must be filled with valid values.");
                    return;
                }

                // Update product
                product.setName(newName);
                inventoryManager.updateProductPrice(product.getId(), newPrice);
                inventoryManager.updateProductQuantity(product.getId(), newQuantity);

                // Save data immediately after update
                saveAllData();
                showInfo("Success", "Product updated successfully.");
                switchView("Current Inventory", createInventoryView());
            } catch (NumberFormatException ex) {
                showError("Invalid Input", "Please enter valid numbers for price and quantity.");
            }
        }
    }

    private void showDeleteProductDialog(Product product) {
        Alert alert = new Alert(Alert.AlertType.CONFIRMATION);
        alert.setTitle("Delete Product");
        alert.setHeaderText("Delete product: " + product.getName());
        alert.setContentText("Are you sure you want to delete this product?\n\n" +
            "ID: " + product.getId() + "\n" +
            "Name: " + product.getName() + "\n" +
            "Price: $" + String.format("%.2f", product.getPrice()) + "\n" +
            "Quantity: " + product.getQuantity() + " units\n\n" +
            "This action cannot be undone.");

        Optional<ButtonType> result = alert.showAndWait();
        if (result.isPresent() && result.get() == ButtonType.OK) {
            if (inventoryManager.deleteProduct(product.getId())) {
                // Save data immediately after deletion
                saveAllData();
                showInfo("Success", "Product '" + product.getName() + "' has been deleted.");
                switchView("Current Inventory", createInventoryView());
            } else {
                showError("Error", "Failed to delete product.");
            }
        }
    }

    private Node createManualAddView() {
        Label title = new Label("Add Item to Inventory");
        title.setFont(Font.font("System", FontWeight.BOLD, 18));
        TextField idField = new TextField();
        idField.setPromptText("Product ID");
        TextField nameField = new TextField();
        nameField.setPromptText("Product Name");
        TextField qtyField = new TextField();
        qtyField.setPromptText("Quantity");
        TextField priceField = new TextField();
        priceField.setPromptText("Selling Price");
        Button saveButton = new Button("Save Item");
        saveButton.getStyleClass().add("button-blue");
        saveButton.setMaxWidth(Double.MAX_VALUE);

        saveButton.setOnAction(e -> {
            try {
                String id = idField.getText().trim();
                String name = nameField.getText().trim();
                int qty = Integer.parseInt(qtyField.getText());
                double price = Double.parseDouble(priceField.getText());

                if (name.isEmpty() || id.isEmpty() || qty < 0 || price < 0) {
                    showError("Invalid Input", "Fields cannot be empty and values must be non-negative.");
                    return;
                }

                Product newBackendProduct = new Product(id, name, price, qty);
                if (inventoryManager.addProduct(newBackendProduct)) {
                    // Save data immediately after adding product
                    saveAllData();
                    showInfo("Success", "Item '" + name + "' added to inventory.");
                    idField.clear();
                    nameField.clear();
                    qtyField.clear();
                    priceField.clear();
                    switchView("Current Inventory", createInventoryView());
                } else {
                    showError("Duplicate Product ID",
                        "A product with ID '" + id + "' already exists in inventory.\n\n" +
                        "Each product must have a unique ID. Please enter a different ID.");
                }
            } catch (NumberFormatException ex) {
                showError("Invalid Number", "Please enter valid numbers for quantity and price.");
            }
        });

        return createCard(title, idField, nameField, qtyField, priceField, saveButton);
    }
    
    private Node createSupplierView() {
        ScrollPane scrollPane = new ScrollPane();
        scrollPane.setFitToWidth(true);
        scrollPane.setFitToHeight(false);
        scrollPane.setVbarPolicy(ScrollPane.ScrollBarPolicy.AS_NEEDED);
        scrollPane.setHbarPolicy(ScrollPane.ScrollBarPolicy.NEVER);
        scrollPane.setStyle("-fx-background-color: #F4F4F4; -fx-background: #F4F4F4;");

        VBox mainContainer = new VBox(20);
        mainContainer.setPadding(new Insets(20));
        mainContainer.setStyle("-fx-background-color: #F4F4F4;");

        // Section 1: Create New Supplier
        VBox createSupplierSection = new VBox(10);
        createSupplierSection.setPadding(new Insets(20));
        createSupplierSection.setStyle("-fx-background-color: white; -fx-border-color: #E0E0E0; -fx-border-width: 1px; -fx-border-radius: 4px; -fx-background-radius: 4px;");

        Label createTitle = new Label("Create New Supplier");
        createTitle.setFont(Font.font("System", FontWeight.BOLD, 18));

        TextField supplierNameField = new TextField();
        supplierNameField.setPromptText("Supplier Name");

        Button createSupplierButton = new Button("Create Supplier");
        createSupplierButton.getStyleClass().add("button-blue");
        createSupplierButton.setMaxWidth(300);

        createSupplierButton.setOnAction(e -> {
            String supplierName = supplierNameField.getText().trim();
            if (supplierName.isEmpty()) {
                showError("Invalid Input", "Supplier name cannot be empty.");
                return;
            }
            Supplier newSupplier = new Supplier(supplierName);
            if (inventoryManager.addSupplier(newSupplier)) {
                // Save data immediately after creating supplier
                saveAllData();
                showInfo("Success", "Supplier '" + supplierName + "' created successfully.");
                supplierNameField.clear();
                switchView("Supplier Configuration", createSupplierView());
            } else {
                showError("Error", "A supplier with this name already exists.");
            }
        });

        createSupplierSection.getChildren().addAll(createTitle, supplierNameField, createSupplierButton);

        // Section 2: Add Product to Supplier Catalog
        VBox addProductSection = new VBox(10);
        addProductSection.setPadding(new Insets(20));
        addProductSection.setStyle("-fx-background-color: white; -fx-border-color: #E0E0E0; -fx-border-width: 1px; -fx-border-radius: 4px; -fx-background-radius: 4px;");

        Label addProductTitle = new Label("Add Product to Supplier Catalog");
        addProductTitle.setFont(Font.font("System", FontWeight.BOLD, 18));

        ComboBox<Supplier> supplierSelector = new ComboBox<>();
        supplierSelector.setPromptText("Select Supplier");
        supplierSelector.getItems().addAll(inventoryManager.getSuppliers());
        supplierSelector.setMaxWidth(Double.MAX_VALUE);
        supplierSelector.setButtonCell(new ListCell<Supplier>() {
            @Override
            protected void updateItem(Supplier item, boolean empty) {
                super.updateItem(item, empty);
                setText(empty || item == null ? null : item.getName());
            }
        });
        supplierSelector.setCellFactory(lv -> new ListCell<Supplier>() {
            @Override
            protected void updateItem(Supplier item, boolean empty) {
                super.updateItem(item, empty);
                setText(empty || item == null ? null : item.getName());
            }
        });

        TextField productNameField = new TextField();
        productNameField.setPromptText("Product Name");

        TextField costPriceField = new TextField();
        costPriceField.setPromptText("Cost Price");

        TextField shipmentDaysField = new TextField();
        shipmentDaysField.setPromptText("Shipment Duration (days)");

        Button addProductButton = new Button("Add to Catalog");
        addProductButton.getStyleClass().add("button-green");
        addProductButton.setMaxWidth(300);

        addProductButton.setOnAction(e -> {
            Supplier selected = supplierSelector.getValue();
            if (selected == null) {
                showError("No Supplier Selected", "Please select a supplier.");
                return;
            }
            try {
                String productName = productNameField.getText().trim();
                double costPrice = Double.parseDouble(costPriceField.getText());
                int shipmentDays = Integer.parseInt(shipmentDaysField.getText());

                if (productName.isEmpty() || costPrice < 0 || shipmentDays < 0) {
                    showError("Invalid Input", "All fields must be filled with valid values.");
                    return;
                }

                SupplierProduct newProduct = new SupplierProduct(productName, costPrice, shipmentDays);
                selected.addProductToCatalog(newProduct);
                // Save data immediately after adding to catalog
                saveAllData();
                showInfo("Success", "Product '" + productName + "' added to " + selected.getName() + "'s catalog.");
                productNameField.clear();
                costPriceField.clear();
                shipmentDaysField.clear();
                switchView("Supplier Configuration", createSupplierView());
            } catch (NumberFormatException ex) {
                showError("Invalid Input", "Please enter valid numbers for cost and shipment days.");
            }
        });

        addProductSection.getChildren().addAll(addProductTitle, supplierSelector, productNameField, costPriceField, shipmentDaysField, addProductButton);

        // Section 3: View All Suppliers
        VBox suppliersListSection = new VBox(15);
        suppliersListSection.setPadding(new Insets(20));
        suppliersListSection.setStyle("-fx-background-color: white; -fx-border-color: #E0E0E0; -fx-border-width: 1px; -fx-border-radius: 4px; -fx-background-radius: 4px;");

        // Header with title and search
        HBox supplierHeader = new HBox(15);
        supplierHeader.setAlignment(Pos.CENTER_LEFT);

        Label suppliersTitle = new Label("Existing Suppliers");
        suppliersTitle.setFont(Font.font("System", FontWeight.BOLD, 18));

        Region headerSpacer = new Region();
        HBox.setHgrow(headerSpacer, Priority.ALWAYS);

        // Search box
        HBox supplierSearchBox = new HBox(8);
        supplierSearchBox.setAlignment(Pos.CENTER_LEFT);
        supplierSearchBox.setStyle("-fx-padding: 5 10; -fx-background-color: #F9F9F9; -fx-background-radius: 4; -fx-border-color: #E0E0E0; -fx-border-width: 1; -fx-border-radius: 4;");

        Label supplierSearchIcon = new Label("🔍");
        supplierSearchIcon.setFont(Font.font(14));

        TextField supplierSearchField = new TextField();
        supplierSearchField.setPromptText("Search suppliers...");
        supplierSearchField.setPrefWidth(200);
        supplierSearchField.setStyle("-fx-background-color: transparent; -fx-border-width: 0; -fx-font-size: 13;");

        supplierSearchBox.getChildren().addAll(supplierSearchIcon, supplierSearchField);

        Label supplierCount = new Label("(" + inventoryManager.getSuppliers().size() + " total)");
        supplierCount.setFont(Font.font(12));
        supplierCount.setStyle("-fx-text-fill: #888;");

        supplierHeader.getChildren().addAll(suppliersTitle, supplierCount, headerSpacer, supplierSearchBox);
        suppliersListSection.getChildren().add(supplierHeader);

        // Container for supplier cards (will be updated dynamically)
        VBox supplierCardsContainer = new VBox(15);
        supplierCardsContainer.setPadding(new Insets(10, 0, 0, 0));

        // Function to update supplier display based on search
        Runnable updateSupplierDisplay = () -> {
            supplierCardsContainer.getChildren().clear();
            String searchText = supplierSearchField.getText().toLowerCase().trim();

            List<Supplier> filteredSuppliers = inventoryManager.getSuppliers().stream()
                .filter(s -> searchText.isEmpty() || s.getName().toLowerCase().contains(searchText))
                .collect(Collectors.toList());

            if (inventoryManager.getSuppliers().isEmpty()) {
                Label noSuppliersLabel = new Label("No suppliers yet. Create one above.");
                noSuppliersLabel.setFont(Font.font(14));
                noSuppliersLabel.setStyle("-fx-text-fill: #888;");
                supplierCardsContainer.getChildren().add(noSuppliersLabel);
                supplierCount.setText("(0 total)");
            } else if (filteredSuppliers.isEmpty()) {
                Label noResultLabel = new Label("🔍 No suppliers found matching \"" + searchText + "\"");
                noResultLabel.setFont(Font.font(14));
                noResultLabel.setStyle("-fx-text-fill: #888;");
                supplierCardsContainer.getChildren().add(noResultLabel);
                supplierCount.setText("(0 of " + inventoryManager.getSuppliers().size() + ")");
            } else {
                int supplierIndex = 1;
                for (Supplier supplier : filteredSuppliers) {
                    VBox supplierCard = createSupplierCard(supplierIndex, supplier);
                    supplierCardsContainer.getChildren().add(supplierCard);
                    supplierIndex++;
                }

                if (searchText.isEmpty()) {
                    supplierCount.setText("(" + filteredSuppliers.size() + " total)");
                } else {
                    supplierCount.setText("(" + filteredSuppliers.size() + " of " + inventoryManager.getSuppliers().size() + ")");
                }
            }
        };

        // Initial display
        updateSupplierDisplay.run();

        // Update when search text changes
        supplierSearchField.textProperty().addListener((obs, oldVal, newVal) -> updateSupplierDisplay.run());

        suppliersListSection.getChildren().add(supplierCardsContainer);

        mainContainer.getChildren().addAll(createSupplierSection, addProductSection, suppliersListSection);
        scrollPane.setContent(mainContainer);
        return scrollPane;
    }

    private VBox createSupplierCard(int index, Supplier supplier) {
        VBox card = new VBox(12);
        card.setPadding(new Insets(15));
        card.setStyle("-fx-background-color: #F9F9F9; -fx-border-color: #D0D0D0; -fx-border-width: 1px; -fx-border-radius: 3px; -fx-background-radius: 3px;");

        // Header with supplier name
        HBox header = new HBox(10);
        header.setAlignment(Pos.CENTER_LEFT);

        Label numberLabel = new Label(index + ". " + supplier.getName());
        numberLabel.setFont(Font.font("System", FontWeight.BOLD, 15));
        numberLabel.setStyle("-fx-text-fill: #2D3447;");

        Region spacer = new Region();
        HBox.setHgrow(spacer, Priority.ALWAYS);

        Label catalogLabel = new Label("Catalog: " + supplier.getProductCatalog().size() + " products");
        catalogLabel.setFont(Font.font(13));
        catalogLabel.setStyle("-fx-text-fill: #666; -fx-padding: 5 10; -fx-background-color: #E8E8E8; -fx-background-radius: 3;");

        header.getChildren().addAll(numberLabel, spacer, catalogLabel);
        card.getChildren().add(header);

        // Show catalog products
        if (!supplier.getProductCatalog().isEmpty()) {
            VBox catalogBox = new VBox(5);
            catalogBox.setPadding(new Insets(5, 0, 0, 15));
            for (SupplierProduct sp : supplier.getProductCatalog()) {
                Label productLabel = new Label("• " + sp.getName() + " - $" + String.format("%.2f", sp.getCostPrice()) + " (" + sp.getShipmentDurationDays() + " days)");
                productLabel.setFont(Font.font(12));
                productLabel.setStyle("-fx-text-fill: #555;");
                catalogBox.getChildren().add(productLabel);
            }
            card.getChildren().add(catalogBox);
        }

        // Action buttons
        HBox actionButtons = new HBox(10);
        actionButtons.setPadding(new Insets(10, 0, 0, 0));
        actionButtons.setAlignment(Pos.CENTER_LEFT);

        Button editButton = new Button("Edit");
        editButton.setStyle("-fx-background-color: #4A90E2; -fx-text-fill: white; -fx-font-weight: bold; -fx-padding: 6 16; -fx-font-size: 12;");
        editButton.setCursor(javafx.scene.Cursor.HAND);
        editButton.setOnAction(e -> showEditSupplierDialog(supplier));

        Button deleteButton = new Button("Delete");
        deleteButton.setStyle("-fx-background-color: #dc3545; -fx-text-fill: white; -fx-font-weight: bold; -fx-padding: 6 16; -fx-font-size: 12;");
        deleteButton.setCursor(javafx.scene.Cursor.HAND);
        deleteButton.setOnAction(e -> showDeleteSupplierDialog(supplier));

        actionButtons.getChildren().addAll(editButton, deleteButton);
        card.getChildren().add(actionButtons);

        return card;
    }

    private void showEditSupplierDialog(Supplier supplier) {
        Dialog<ButtonType> dialog = new Dialog<>();
        dialog.setTitle("Edit Supplier");
        dialog.setHeaderText("Edit supplier: " + supplier.getName());

        // Create form
        GridPane grid = new GridPane();
        grid.setHgap(10);
        grid.setVgap(10);
        grid.setPadding(new Insets(20));

        TextField nameField = new TextField(supplier.getName());
        nameField.setPromptText("Supplier Name");

        grid.add(new Label("Supplier Name:"), 0, 0);
        grid.add(nameField, 1, 0);

        dialog.getDialogPane().setContent(grid);
        dialog.getDialogPane().getButtonTypes().addAll(ButtonType.OK, ButtonType.CANCEL);

        Optional<ButtonType> result = dialog.showAndWait();
        if (result.isPresent() && result.get() == ButtonType.OK) {
            String newName = nameField.getText().trim();

            if (newName.isEmpty()) {
                showError("Invalid Input", "Supplier name cannot be empty.");
                return;
            }

            // Check if new name conflicts with another supplier
            if (!newName.equals(supplier.getName()) && inventoryManager.findSupplierByName(newName) != null) {
                showError("Duplicate Name", "A supplier with this name already exists.");
                return;
            }

            // Update supplier name
            supplier.setName(newName);
            saveAllData();
            showInfo("Success", "Supplier updated successfully.");
            switchView("Supplier Configuration", createSupplierView());
        }
    }

    private void showDeleteSupplierDialog(Supplier supplier) {
        Alert alert = new Alert(Alert.AlertType.CONFIRMATION);
        alert.setTitle("Delete Supplier");
        alert.setHeaderText("Delete supplier: " + supplier.getName());
        alert.setContentText("Are you sure you want to delete this supplier?\n\n" +
            "Name: " + supplier.getName() + "\n" +
            "Catalog Products: " + supplier.getProductCatalog().size() + "\n\n" +
            "This will remove the supplier and all products in their catalog.\n" +
            "This action cannot be undone.");

        Optional<ButtonType> result = alert.showAndWait();
        if (result.isPresent() && result.get() == ButtonType.OK) {
            if (inventoryManager.deleteSupplier(supplier.getName())) {
                saveAllData();
                showInfo("Success", "Supplier '" + supplier.getName() + "' has been deleted.");
                switchView("Supplier Configuration", createSupplierView());
            } else {
                showError("Error", "Failed to delete supplier.");
            }
        }
    }

    private Node createShipmentDetailsView() {
        ScrollPane scrollPane = new ScrollPane();
        scrollPane.setFitToWidth(true);
        scrollPane.setFitToHeight(true);
        scrollPane.setVbarPolicy(ScrollPane.ScrollBarPolicy.AS_NEEDED);
        scrollPane.setHbarPolicy(ScrollPane.ScrollBarPolicy.NEVER);
        scrollPane.setStyle("-fx-background-color: #F4F4F4; -fx-background: #F4F4F4;");

        VBox mainContainer = new VBox(20);
        mainContainer.setPadding(new Insets(20));
        mainContainer.setStyle("-fx-background-color: #F4F4F4;");

        // Summary card
        VBox summaryCard = new VBox(15);
        summaryCard.setPadding(new Insets(20));
        summaryCard.setStyle("-fx-background-color: white; -fx-border-color: #E0E0E0; -fx-border-width: 1px; -fx-border-radius: 4px; -fx-background-radius: 4px;");

        Label summaryTitle = new Label("Shipment Summary");
        summaryTitle.setFont(Font.font("System", FontWeight.BOLD, 18));

        int totalShipments = inventoryManager.getPendingShipments().size();
        int inTransit = inventoryManager.getInTransitShipments().size();
        int arrived = inventoryManager.getArrivedShipments().size();

        HBox statsBox = new HBox(40);
        statsBox.setPadding(new Insets(10, 0, 0, 0));

        VBox totalBox = createStatBox("Total Shipments", String.valueOf(totalShipments), "#4A90E2");
        VBox transitBox = createStatBox("In Transit", String.valueOf(inTransit), "#ffc107");
        VBox arrivedBox = createStatBox("Arrived", String.valueOf(arrived), "#28a745");

        statsBox.getChildren().addAll(totalBox, transitBox, arrivedBox);
        summaryCard.getChildren().addAll(summaryTitle, statsBox);

        mainContainer.getChildren().add(summaryCard);

        // Process all arrived shipments button
        if (arrived > 0) {
            Button processAllButton = new Button("Deliver All Arrived Shipments (" + arrived + ")");
            processAllButton.setStyle("-fx-background-color: #28a745; -fx-text-fill: white; -fx-font-weight: bold; -fx-padding: 12 24; -fx-font-size: 14;");
            processAllButton.setCursor(javafx.scene.Cursor.HAND);
            processAllButton.setOnAction(e -> {
                int delivered = inventoryManager.processArrivedShipments();
                saveAllData();
                showInfo("Shipments Delivered", delivered + " shipment(s) have been delivered to inventory.");
                switchView("Shipment Details", createShipmentDetailsView());
            });

            HBox buttonBox = new HBox(processAllButton);
            buttonBox.setPadding(new Insets(0, 20, 0, 20));
            mainContainer.getChildren().add(buttonBox);
        }

        // Display shipments
        if (totalShipments == 0) {
            VBox emptyCard = new VBox(15);
            emptyCard.setPadding(new Insets(40));
            emptyCard.setAlignment(Pos.CENTER);
            emptyCard.setStyle("-fx-background-color: white; -fx-border-color: #E0E0E0; -fx-border-width: 1px; -fx-border-radius: 4px; -fx-background-radius: 4px;");

            Label emptyLabel = new Label("📬 No Pending Shipments");
            emptyLabel.setFont(Font.font("System", FontWeight.BOLD, 24));
            emptyLabel.setStyle("-fx-text-fill: #888;");

            Label hintLabel = new Label("Place an order to see shipments here");
            hintLabel.setFont(Font.font(14));
            hintLabel.setStyle("-fx-text-fill: #999;");

            emptyCard.getChildren().addAll(emptyLabel, hintLabel);
            mainContainer.getChildren().add(emptyCard);
        } else {
            // Show arrived shipments first
            if (arrived > 0) {
                Label arrivedTitle = new Label("Ready for Delivery (" + arrived + ")");
                arrivedTitle.setFont(Font.font("System", FontWeight.BOLD, 16));
                arrivedTitle.setStyle("-fx-text-fill: #28a745; -fx-padding: 10 0 0 0;");
                mainContainer.getChildren().add(arrivedTitle);

                for (com.supplyvision.model.ShipmentDetails shipment : inventoryManager.getArrivedShipments()) {
                    VBox shipmentCard = createShipmentCard(shipment, true);
                    mainContainer.getChildren().add(shipmentCard);
                }
            }

            // Show in-transit shipments
            if (inTransit > 0) {
                Label transitTitle = new Label("In Transit (" + inTransit + ")");
                transitTitle.setFont(Font.font("System", FontWeight.BOLD, 16));
                transitTitle.setStyle("-fx-text-fill: #ffc107; -fx-padding: 10 0 0 0;");
                mainContainer.getChildren().add(transitTitle);

                for (com.supplyvision.model.ShipmentDetails shipment : inventoryManager.getInTransitShipments()) {
                    VBox shipmentCard = createShipmentCard(shipment, false);
                    mainContainer.getChildren().add(shipmentCard);
                }
            }
        }

        scrollPane.setContent(mainContainer);
        return scrollPane;
    }

    private VBox createStatBox(String label, String value, String color) {
        VBox box = new VBox(5);
        box.setAlignment(Pos.CENTER);

        Label valueLabel = new Label(value);
        valueLabel.setFont(Font.font("System", FontWeight.BOLD, 32));
        valueLabel.setStyle("-fx-text-fill: " + color + ";");

        Label titleLabel = new Label(label);
        titleLabel.setFont(Font.font("System", FontWeight.NORMAL, 13));
        titleLabel.setStyle("-fx-text-fill: #666;");

        box.getChildren().addAll(valueLabel, titleLabel);
        return box;
    }

    private VBox createShipmentCard(com.supplyvision.model.ShipmentDetails shipment, boolean hasArrived) {
        VBox card = new VBox(12);
        card.setPadding(new Insets(20));
        String borderColor = hasArrived ? "#28a745" : "#ffc107";
        card.setStyle("-fx-background-color: white; -fx-border-color: " + borderColor + "; -fx-border-width: 2px; -fx-border-radius: 4px; -fx-background-radius: 4px;");

        // Header
        HBox header = new HBox(15);
        header.setAlignment(Pos.CENTER_LEFT);

        Label productName = new Label(shipment.getProductName());
        productName.setFont(Font.font("System", FontWeight.BOLD, 18));
        productName.setStyle("-fx-text-fill: #2D3447;");

        Region spacer = new Region();
        HBox.setHgrow(spacer, Priority.ALWAYS);

        Label statusBadge = new Label(hasArrived ? "ARRIVED" : "IN TRANSIT");
        statusBadge.setFont(Font.font("System", FontWeight.BOLD, 11));
        statusBadge.setPadding(new Insets(5, 12, 5, 12));
        statusBadge.setStyle("-fx-background-color: " + borderColor + "; -fx-text-fill: white; -fx-background-radius: 3;");

        header.getChildren().addAll(productName, spacer, statusBadge);

        // Shipment details grid
        GridPane detailsGrid = new GridPane();
        detailsGrid.setHgap(40);
        detailsGrid.setVgap(12);
        detailsGrid.setPadding(new Insets(15, 0, 0, 0));

        // Column 1
        addDetailRow(detailsGrid, 0, 0, "Product ID:", shipment.getProductId());
        addDetailRow(detailsGrid, 0, 1, "Quantity:", shipment.getQuantity() + " units");
        addDetailRow(detailsGrid, 0, 2, "Selling Price:", String.format("$%.2f", shipment.getSellingPrice()));

        // Column 2
        addDetailRow(detailsGrid, 1, 0, "Order Time:", shipment.getOrderTime().format(java.time.format.DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss")));
        addDetailRow(detailsGrid, 1, 1, "Shipment Duration:", shipment.getShipmentDurationDays() + " days");
        addDetailRow(detailsGrid, 1, 2, "Expected Arrival:", shipment.getExpectedArrivalTime().format(java.time.format.DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss")));

        // Column 3
        if (!hasArrived) {
            Label timeLabel = new Label("Time Remaining:");
            timeLabel.setFont(Font.font("System", FontWeight.BOLD, 12));
            timeLabel.setStyle("-fx-text-fill: #666;");

            Label timeValue = new Label(shipment.getTimeRemaining());
            timeValue.setFont(Font.font("System", FontWeight.BOLD, 20));
            timeValue.setStyle("-fx-text-fill: #ffc107;");

            VBox timeBox = new VBox(5);
            timeBox.getChildren().addAll(timeLabel, timeValue);
            detailsGrid.add(timeBox, 2, 0, 1, 3);
        }

        card.getChildren().addAll(header, new Separator(), detailsGrid);

        // Deliver button for arrived shipments
        if (hasArrived) {
            Button deliverButton = new Button("Deliver to Inventory");
            deliverButton.setStyle("-fx-background-color: #28a745; -fx-text-fill: white; -fx-font-weight: bold; -fx-padding: 10 24;");
            deliverButton.setCursor(javafx.scene.Cursor.HAND);
            deliverButton.setOnAction(e -> {
                // Process this specific shipment
                if (shipment.canBeDelivered()) {
                    com.supplyvision.model.Product product = shipment.createProduct();

                    if (inventoryManager.getInventory().containsKey(product.getId())) {
                        // Update existing product
                        com.supplyvision.model.Product existing = inventoryManager.getInventory().get(product.getId());
                        existing.setQuantity(existing.getQuantity() + product.getQuantity());
                    } else {
                        // Add new product
                        inventoryManager.getInventory().put(product.getId(), product);
                    }

                    shipment.markAsDelivered();
                    inventoryManager.getPendingShipments().remove(shipment);
                    saveAllData();

                    showInfo("Shipment Delivered",
                        "Product '" + shipment.getProductName() + "' has been delivered to inventory.\n" +
                        "Quantity: " + shipment.getQuantity() + " units");
                    switchView("Shipment Details", createShipmentDetailsView());
                }
            });

            HBox buttonBox = new HBox(deliverButton);
            buttonBox.setPadding(new Insets(10, 0, 0, 0));
            card.getChildren().add(buttonBox);
        }

        return card;
    }

    private void addDetailRow(GridPane grid, int col, int row, String label, String value) {
        VBox box = new VBox(3);

        Label labelText = new Label(label);
        labelText.setFont(Font.font("System", FontWeight.BOLD, 11));
        labelText.setStyle("-fx-text-fill: #888;");

        Label valueText = new Label(value);
        valueText.setFont(Font.font("System", FontWeight.NORMAL, 14));
        valueText.setStyle("-fx-text-fill: #2D3447;");

        box.getChildren().addAll(labelText, valueText);
        grid.add(box, col, row);
    }

    private Node createOrderView() {
        ScrollPane scrollPane = new ScrollPane();
        scrollPane.setFitToWidth(true);
        scrollPane.setFitToHeight(false);
        scrollPane.setVbarPolicy(ScrollPane.ScrollBarPolicy.AS_NEEDED);
        scrollPane.setHbarPolicy(ScrollPane.ScrollBarPolicy.NEVER);
        scrollPane.setStyle("-fx-background-color: #F4F4F4; -fx-background: #F4F4F4;");

        VBox mainContainer = new VBox(20);
        mainContainer.setPadding(new Insets(20));
        mainContainer.setStyle("-fx-background-color: #F4F4F4;");

        // Check if there are suppliers
        if (inventoryManager.getSuppliers().isEmpty()) {
            VBox emptyCard = new VBox(15);
            emptyCard.setPadding(new Insets(30));
            emptyCard.setStyle("-fx-background-color: white; -fx-border-color: #E0E0E0; -fx-border-width: 1px; -fx-border-radius: 4px; -fx-background-radius: 4px;");

            Label emptyLabel = new Label("No suppliers available.");
            emptyLabel.setFont(Font.font(16));
            Label hintLabel = new Label("Please go to Supplier Configuration to add suppliers first.");
            hintLabel.setFont(Font.font(14));
            hintLabel.setStyle("-fx-text-fill: #666;");

            emptyCard.getChildren().addAll(emptyLabel, hintLabel);
            mainContainer.getChildren().add(emptyCard);
            scrollPane.setContent(mainContainer);
            return scrollPane;
        }

        // Add Product Form Card
        VBox orderCard = new VBox(15);
        orderCard.setPadding(new Insets(20));
        orderCard.setStyle("-fx-background-color: white; -fx-border-color: #E0E0E0; -fx-border-width: 1px; -fx-border-radius: 4px; -fx-background-radius: 4px;");

        Label title = new Label("Add Products to Order");
        title.setFont(Font.font("System", FontWeight.BOLD, 18));

        // Step 1: Select Supplier
        Label step1Label = new Label("Step 1: Select Supplier");
        step1Label.setFont(Font.font("System", FontWeight.BOLD, 14));

        ComboBox<Supplier> supplierSelector = new ComboBox<>();
        supplierSelector.setPromptText("Choose a supplier");
        supplierSelector.getItems().addAll(inventoryManager.getSuppliers());
        supplierSelector.setMaxWidth(Double.MAX_VALUE);
        supplierSelector.setButtonCell(new ListCell<Supplier>() {
            @Override
            protected void updateItem(Supplier item, boolean empty) {
                super.updateItem(item, empty);
                setText(empty || item == null ? null : item.getName());
            }
        });
        supplierSelector.setCellFactory(lv -> new ListCell<Supplier>() {
            @Override
            protected void updateItem(Supplier item, boolean empty) {
                super.updateItem(item, empty);
                setText(empty || item == null ? null : item.getName());
            }
        });

        // Catalog display area
        VBox catalogDisplay = new VBox(10);
        catalogDisplay.setPadding(new Insets(10));
        catalogDisplay.setStyle("-fx-background-color: #F9F9F9; -fx-border-color: #E0E0E0; -fx-border-width: 1px; -fx-border-radius: 3px;");
        catalogDisplay.setVisible(false);

        // Step 2: Select Product
        Label step2Label = new Label("Step 2: Select Product from Catalog");
        step2Label.setFont(Font.font("System", FontWeight.BOLD, 14));
        step2Label.setVisible(false);

        ComboBox<SupplierProduct> productSelector = new ComboBox<>();
        productSelector.setPromptText("Choose a product");
        productSelector.setMaxWidth(Double.MAX_VALUE);
        productSelector.setVisible(false);
        productSelector.setButtonCell(new ListCell<SupplierProduct>() {
            @Override
            protected void updateItem(SupplierProduct item, boolean empty) {
                super.updateItem(item, empty);
                setText(empty || item == null ? null : item.getName());
            }
        });
        productSelector.setCellFactory(lv -> new ListCell<SupplierProduct>() {
            @Override
            protected void updateItem(SupplierProduct item, boolean empty) {
                super.updateItem(item, empty);
                setText(empty || item == null ? null : item.getName());
            }
        });

        // Step 3: Order Details
        Label step3Label = new Label("Step 3: Order Details");
        step3Label.setFont(Font.font("System", FontWeight.BOLD, 14));
        step3Label.setVisible(false);

        VBox orderDetailsBox = new VBox(10);
        orderDetailsBox.setVisible(false);

        Label costInfoLabel = new Label();
        costInfoLabel.setFont(Font.font(13));
        costInfoLabel.setStyle("-fx-text-fill: #666;");

        // Product ID field with label
        Label idFieldLabel = new Label("Product ID for Inventory:");
        idFieldLabel.setFont(Font.font("System", FontWeight.BOLD, 12));
        idFieldLabel.setStyle("-fx-text-fill: #555;");

        TextField productIdField = new TextField();
        productIdField.setPromptText("Enter unique product ID");

        // Quantity field with label
        Label qtyFieldLabel = new Label("Quantity to Order:");
        qtyFieldLabel.setFont(Font.font("System", FontWeight.BOLD, 12));
        qtyFieldLabel.setStyle("-fx-text-fill: #555;");

        TextField quantityField = new TextField();
        quantityField.setPromptText("Enter quantity");

        // Selling Price field with label
        Label priceFieldLabel = new Label("Selling Price:");
        priceFieldLabel.setFont(Font.font("System", FontWeight.BOLD, 12));
        priceFieldLabel.setStyle("-fx-text-fill: #555;");

        TextField sellingPriceField = new TextField();
        sellingPriceField.setPromptText("Price you'll sell it for");

        Label totalCostLabel = new Label("Total Cost: $0.00");
        totalCostLabel.setFont(Font.font("System", FontWeight.BOLD, 15));
        totalCostLabel.setStyle("-fx-text-fill: #2D3447;");

        Button placeOrderButton = new Button("Place Order");
        placeOrderButton.getStyleClass().add("button-green");
        placeOrderButton.setMaxWidth(300);

        orderDetailsBox.getChildren().addAll(
            costInfoLabel,
            idFieldLabel, productIdField,
            qtyFieldLabel, quantityField,
            priceFieldLabel, sellingPriceField,
            totalCostLabel, placeOrderButton
        );

        // Supplier selection handler
        supplierSelector.setOnAction(e -> {
            Supplier selected = supplierSelector.getValue();
            if (selected != null) {
                catalogDisplay.setVisible(true);
                catalogDisplay.getChildren().clear();

                Label catalogTitle = new Label(selected.getName() + "'s Catalog:");
                catalogTitle.setFont(Font.font("System", FontWeight.BOLD, 13));
                catalogDisplay.getChildren().add(catalogTitle);

                if (selected.getProductCatalog().isEmpty()) {
                    Label noCatalog = new Label("This supplier has no products in their catalog yet.");
                    noCatalog.setFont(Font.font(12));
                    noCatalog.setStyle("-fx-text-fill: #888;");
                    catalogDisplay.getChildren().add(noCatalog);

                    step2Label.setVisible(false);
                    productSelector.setVisible(false);
                    step3Label.setVisible(false);
                    orderDetailsBox.setVisible(false);
                } else {
                    for (SupplierProduct sp : selected.getProductCatalog()) {
                        Label prodLabel = new Label("• " + sp.getName() + " - Cost: $" + String.format("%.2f", sp.getCostPrice()) + " (Ships in " + sp.getShipmentDurationDays() + " days)");
                        prodLabel.setFont(Font.font(12));
                        catalogDisplay.getChildren().add(prodLabel);
                    }

                    step2Label.setVisible(true);
                    productSelector.setVisible(true);
                    productSelector.getItems().clear();
                    productSelector.getItems().addAll(selected.getProductCatalog());
                    productSelector.setValue(null);

                    step3Label.setVisible(false);
                    orderDetailsBox.setVisible(false);
                }
            }
        });

        // Product selection handler
        productSelector.setOnAction(e -> {
            SupplierProduct selected = productSelector.getValue();
            if (selected != null) {
                step3Label.setVisible(true);
                orderDetailsBox.setVisible(true);

                costInfoLabel.setText("Cost per unit: $" + String.format("%.2f", selected.getCostPrice()) + " | Delivery time: " + selected.getShipmentDurationDays() + " days");

                // Auto-fill product ID with product name (user can change)
                productIdField.setText(selected.getName().toLowerCase().replaceAll("\\s+", "_"));

                // Update total when quantity changes
                quantityField.textProperty().addListener((obs, oldVal, newVal) -> {
                    try {
                        int qty = Integer.parseInt(newVal);
                        double total = qty * selected.getCostPrice();
                        totalCostLabel.setText("Total Cost: $" + String.format("%.2f", total));
                    } catch (NumberFormatException ex) {
                        totalCostLabel.setText("Total Cost: $0.00");
                    }
                });
            }
        });

        // Place order handler
        placeOrderButton.setOnAction(e -> {
            Supplier selectedSupplier = supplierSelector.getValue();
            SupplierProduct selectedProduct = productSelector.getValue();

            if (selectedSupplier == null || selectedProduct == null) {
                showError("Incomplete Selection", "Please select both a supplier and a product.");
                return;
            }

            try {
                int quantity = Integer.parseInt(quantityField.getText());
                String productId = productIdField.getText().trim();
                double sellingPrice = Double.parseDouble(sellingPriceField.getText());

                if (quantity <= 0 || productId.isEmpty() || sellingPrice < 0) {
                    showError("Invalid Input", "Please enter valid values for all fields.");
                    return;
                }

                // Check if product ID already exists
                if (inventoryManager.findProductById(productId) != null) {
                    showError("Duplicate Product ID",
                        "A product with ID '" + productId + "' already exists in inventory.\n\n" +
                        "Each product must have a unique ID. Please enter a different ID.");
                    return;
                }

                // Create shipment (product will be added to inventory after delivery)
                inventoryManager.createShipment(productId, selectedProduct.getName(), quantity, sellingPrice, selectedProduct.getShipmentDurationDays());

                // Save data immediately after placing order
                saveAllData();

                double totalCost = quantity * selectedProduct.getCostPrice();
                showInfo("Order Placed Successfully",
                    "Ordered " + quantity + " units of " + selectedProduct.getName() +
                    "\nTotal Cost: $" + String.format("%.2f", totalCost) +
                    "\nExpected Delivery: " + selectedProduct.getShipmentDurationDays() + " days" +
                    "\n\nShipment created! Product will be added to inventory after arrival." +
                    "\nCheck 'Shipment Details' to track your order.");

                // Clear form
                quantityField.clear();
                productIdField.clear();
                sellingPriceField.clear();
                productSelector.setValue(null);
                supplierSelector.setValue(null);
                catalogDisplay.setVisible(false);
                step2Label.setVisible(false);
                productSelector.setVisible(false);
                step3Label.setVisible(false);
                orderDetailsBox.setVisible(false);

            } catch (NumberFormatException ex) {
                showError("Invalid Input", "Please enter valid numbers for quantity and selling price.");
            }
        });

        orderCard.getChildren().addAll(
            title,
            step1Label,
            supplierSelector,
            catalogDisplay,
            step2Label,
            productSelector,
            step3Label,
            orderDetailsBox
        );

        mainContainer.getChildren().add(orderCard);
        scrollPane.setContent(mainContainer);
        return scrollPane;
    }

    private Node createSellProductView() {
        Label title = new Label("Sell Product from Inventory");
        title.setFont(Font.font("System", FontWeight.BOLD, 18));

        // Simple product list - work directly with Product
        ObservableList<Product> items = FXCollections.observableArrayList(
            inventoryManager.getInventory().values()
        );

        ComboBox<Product> productSelector = new ComboBox<>(items);
        productSelector.setPromptText("Select a Product");
        productSelector.setMaxWidth(Double.MAX_VALUE);

        TextField quantityField = new TextField();
        quantityField.setPromptText("Quantity to Sell");

        Label totalLabel = new Label("Total: $0.00");
        totalLabel.setFont(Font.font("System", FontWeight.BOLD, 16));
        totalLabel.setStyle("-fx-text-fill: #2D3447;");

        Button sellButton = new Button("Confirm Sale");
        sellButton.getStyleClass().add("button-green");
        sellButton.setMaxWidth(Double.MAX_VALUE);

        Runnable updateTotal = () -> {
            Product selected = productSelector.getValue();
            if (selected == null || quantityField.getText().isEmpty()) {
                totalLabel.setText("Total: $0.00");
                return;
            }
            try {
                int qty = Integer.parseInt(quantityField.getText());
                totalLabel.setText(qty > 0 ? String.format("Total: $%.2f", selected.getPrice() * qty) : "Total: $0.00");
            } catch (NumberFormatException e) {
                totalLabel.setText("Total: $0.00");
            }
        };

        productSelector.valueProperty().addListener((obs, old, val) -> updateTotal.run());
        quantityField.textProperty().addListener((obs, old, val) -> updateTotal.run());

        sellButton.setOnAction(e -> {
            Product selected = productSelector.getValue();
            if (selected == null) {
                showError("No Product Selected", "Please select a product to sell.");
                return;
            }
            try {
                int qtyToSell = Integer.parseInt(quantityField.getText());

                int result = inventoryManager.sellProduct(selected.getId(), qtyToSell);

                if (result == 1) { // Success
                    // Save data immediately after sale
                    saveAllData();
                    showInfo("Sale Confirmed", "Sold " + qtyToSell + " units of " + selected.getName() + ".");
                    productSelector.setValue(null);
                    quantityField.clear();
                    // Refresh the inventory view
                    switchView("Current Inventory", createInventoryView());
                } else if (result == 0) { // Not enough stock
                    showError("Insufficient Stock", "Cannot sell " + qtyToSell + " units. Only " + selected.getQuantity() + " available.");
                } else { // Product not found
                    showError("Error", "Product not found in backend.");
                }
            } catch (NumberFormatException ex) {
                showError("Invalid Quantity", "Please enter a valid number for the quantity.");
            }
        });

        return createCard(title, productSelector, quantityField, totalLabel, sellButton);
    }

    private Node createHistoryView() {
        System.out.println("\n=== Creating History View ===");
        System.out.println("History Manager has " + inventoryManager.getHistoryLogs().size() + " log entries");

        ScrollPane scrollPane = new ScrollPane();
        scrollPane.setFitToWidth(true);
        scrollPane.setFitToHeight(true);
        scrollPane.setVbarPolicy(ScrollPane.ScrollBarPolicy.AS_NEEDED);
        scrollPane.setHbarPolicy(ScrollPane.ScrollBarPolicy.NEVER);
        scrollPane.setStyle("-fx-background-color: #F4F4F4; -fx-background: #F4F4F4;");

        VBox mainContainer = new VBox(12);
        mainContainer.setPadding(new Insets(20));
        mainContainer.setStyle("-fx-background-color: #F4F4F4;");

        List<LogEntry> logs = inventoryManager.getHistoryLogs();

        if (logs.isEmpty()) {
            VBox emptyCard = new VBox(15);
            emptyCard.setPadding(new Insets(40));
            emptyCard.setAlignment(Pos.CENTER);
            emptyCard.setStyle("-fx-background-color: white; -fx-border-color: #E0E0E0; -fx-border-width: 1px; -fx-border-radius: 4px; -fx-background-radius: 4px;");

            Label emptyLabel = new Label("📜 No History Available");
            emptyLabel.setFont(Font.font("System", FontWeight.BOLD, 24));
            emptyLabel.setStyle("-fx-text-fill: #888;");

            Label hintLabel = new Label("Operations will be logged here as you use the system");
            hintLabel.setFont(Font.font(14));
            hintLabel.setStyle("-fx-text-fill: #999;");

            emptyCard.getChildren().addAll(emptyLabel, hintLabel);
            mainContainer.getChildren().add(emptyCard);
        } else {
            // Display logs in reverse order (newest first)
            for (int i = logs.size() - 1; i >= 0; i--) {
                LogEntry log = logs.get(i);
                VBox logCard = createHistoryCard(logs.size() - i, log);
                mainContainer.getChildren().add(logCard);
            }
        }

        scrollPane.setContent(mainContainer);
        return scrollPane;
    }

    private VBox createHistoryCard(int index, LogEntry log) {
        VBox card = new VBox(10);
        card.setPadding(new Insets(15));
        card.setStyle("-fx-background-color: white; -fx-border-color: #E0E0E0; -fx-border-width: 1px; -fx-border-radius: 4px; -fx-background-radius: 4px;");

        // Header with operation type and timestamp
        HBox header = new HBox(15);
        header.setAlignment(Pos.CENTER_LEFT);

        // Operation badge
        Label operationBadge = new Label(log.getOperation().toString());
        operationBadge.setFont(Font.font("System", FontWeight.BOLD, 12));
        operationBadge.setPadding(new Insets(5, 12, 5, 12));
        operationBadge.setStyle("-fx-background-radius: 3; -fx-text-fill: white;");

        // Color code by operation type
        switch (log.getOperation().toString()) {
            case "CREATE" -> operationBadge.setStyle(operationBadge.getStyle() + " -fx-background-color: #28a745;");
            case "ORDER" -> operationBadge.setStyle(operationBadge.getStyle() + " -fx-background-color: #4A90E2;");
            case "SELL" -> operationBadge.setStyle(operationBadge.getStyle() + " -fx-background-color: #ffc107;");
            case "UPDATE" -> operationBadge.setStyle(operationBadge.getStyle() + " -fx-background-color: #17a2b8;");
            case "DELETE" -> operationBadge.setStyle(operationBadge.getStyle() + " -fx-background-color: #dc3545;");
        }

        // Entity type
        Label entityLabel = new Label(log.getEntityType());
        entityLabel.setFont(Font.font("System", FontWeight.BOLD, 13));
        entityLabel.setStyle("-fx-text-fill: #2D3447; -fx-padding: 5 10; -fx-background-color: #F0F0F0; -fx-background-radius: 3;");

        Region spacer = new Region();
        HBox.setHgrow(spacer, Priority.ALWAYS);

        // Timestamp
        Label timestampLabel = new Label(log.getTimestamp().format(java.time.format.DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss")));
        timestampLabel.setFont(Font.font("System", FontWeight.NORMAL, 12));
        timestampLabel.setStyle("-fx-text-fill: #888;");

        header.getChildren().addAll(operationBadge, entityLabel, spacer, timestampLabel);

        // Details
        Label detailsLabel = new Label(log.getDetails());
        detailsLabel.setFont(Font.font(14));
        detailsLabel.setStyle("-fx-text-fill: #555; -fx-padding: 5 0 0 30;");
        detailsLabel.setWrapText(true);

        card.getChildren().addAll(header, detailsLabel);
        return card;
    }

    private void showError(String title, String message) {
        Alert alert = new Alert(Alert.AlertType.ERROR);
        alert.setTitle(title);
        alert.setHeaderText(null);
        alert.setContentText(message);
        alert.showAndWait();
    }
    
    private void showInfo(String title, String message) {
        Alert alert = new Alert(Alert.AlertType.INFORMATION);
        alert.setTitle(title);
        alert.setHeaderText(null);
        alert.setContentText(message);
        alert.showAndWait();
    }

    public static void main(String[] args) {
        launch(args);
    }
}