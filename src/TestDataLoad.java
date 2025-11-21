import com.supplyvision.service.DataManager;
import com.supplyvision.model.Product;

public class TestDataLoad {
    public static void main(String[] args) {
        System.out.println("Testing DataManager.loadData()...");
        DataManager.AppData appData = DataManager.loadData();

        System.out.println("\nLoaded " + appData.inventory.size() + " products:");
        for (Product p : appData.inventory.values()) {
            System.out.println("  - " + p.getName() + " (ID: " + p.getId() + ", Qty: " + p.getQuantity() + ", Price: $" + p.getPrice() + ")");
        }

        System.out.println("\nLoaded " + appData.suppliers.size() + " suppliers:");
        appData.suppliers.keySet().forEach(s -> System.out.println("  - " + s));

        System.out.println("\nLoaded " + appData.historyLogs.size() + " history log entries");

        System.out.println("\nLoaded " + appData.pendingShipments.size() + " pending shipments");
    }
}
