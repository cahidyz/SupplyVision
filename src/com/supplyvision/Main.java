package com.supplyvision;

import com.supplyvision.service.DataManager;
import com.supplyvision.service.InventoryManager;
import com.supplyvision.ui.ConsoleUI;

public class Main {

    public static void main(String[] args) {
        // 1. Load data on startup
        DataManager.AppData appData = DataManager.loadData();

        // 2. Initialize the business logic component with data
        InventoryManager inventoryManager = new InventoryManager(appData.inventory, appData.historyLogs, appData.suppliers, appData.pendingShipments);

        // 3. Initialize the UI component and run the application
        ConsoleUI consoleUI = new ConsoleUI(inventoryManager);
        consoleUI.run(); // This method contains the main loop

        // 4. After the UI loop finishes (on exit), save the data
        appData.inventory = inventoryManager.getInventory();
        appData.historyLogs = inventoryManager.getHistoryLogs();
        appData.suppliers = inventoryManager.getSuppliersMap();
        appData.pendingShipments = inventoryManager.getPendingShipments();
        DataManager.saveData(appData);

        System.out.println("Data saved successfully.");
    }
}
