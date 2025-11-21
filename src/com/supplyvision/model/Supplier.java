package com.supplyvision.model;

import java.util.ArrayList;
import java.util.List;

public class Supplier {
    private String name;
    private List<SupplierProduct> productCatalog;

    public Supplier(String name) {
        this.name = name;
        this.productCatalog = new ArrayList<>();
    }

    public String getName() {
        return name;
    }

    public void setName(String name) {
        this.name = name;
    }

    public List<SupplierProduct> getProductCatalog() {
        return productCatalog;
    }

    public void addProductToCatalog(SupplierProduct product) {
        this.productCatalog.add(product);
    }
}
