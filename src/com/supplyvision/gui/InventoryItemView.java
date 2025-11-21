package com.supplyvision.gui;

import com.supplyvision.model.Product;
import javafx.beans.property.*;

/**
 * View model class that wraps a Product for display in JavaFX TableView.
 * Provides JavaFX properties for data binding.
 */
public class InventoryItemView {
    private final StringProperty name;
    private final IntegerProperty quantity;
    private final DoubleProperty sellingPrice;
    private final Product product;

    public InventoryItemView(Product product) {
        this.product = product;
        this.name = new SimpleStringProperty(product.getName());
        this.quantity = new SimpleIntegerProperty(product.getQuantity());
        this.sellingPrice = new SimpleDoubleProperty(product.getPrice());
    }

    // Property getters (required for PropertyValueFactory)
    public StringProperty nameProperty() {
        return name;
    }

    public IntegerProperty quantityProperty() {
        return quantity;
    }

    public DoubleProperty sellingPriceProperty() {
        return sellingPrice;
    }

    // Value getters (required for PropertyValueFactory)
    public String getName() {
        return name.get();
    }

    public int getQuantity() {
        return quantity.get();
    }

    public double getSellingPrice() {
        return sellingPrice.get();
    }

    // Get the underlying product
    public Product getProduct() {
        return product;
    }
}