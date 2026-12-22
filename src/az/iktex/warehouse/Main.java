package az.iktex.warehouse;

import az.iktex.warehouse.exception.CriticalSystemFailureException;
import az.iktex.warehouse.exception.InvalidOrderException;
import az.iktex.warehouse.exception.ProductOutOfStockException;
import az.iktex.warehouse.exception.WarehouseConnectionException;
import az.iktex.warehouse.model.Order;
import az.iktex.warehouse.model.OrderResult;
import az.iktex.warehouse.model.Product;

import java.io.IOException;
import java.net.SocketTimeoutException;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Random;

public class Main {

    // Bu seed ilə 10%-lik xəta məhz 4-cü sifarişə düşür və hər ssenari hər dəfə eyni alınır.
    // Tam təsadüfi variant üçün new Warehouse() yazmaq kifayətdir
    private static final long SEED = 29;
    private static final String LOG_FILE = "warehouse.log";

    public static void main(String[] args) {
        Random random = new Random(SEED);
        Warehouse warehouse = new Warehouse(() -> new WarehouseConnection(random));
        createProducts().forEach(warehouse::addProduct);
        createTestOrders().forEach(warehouse::addOrder);

        List<OrderResult> results = new ArrayList<>();
        for (Order order = warehouse.nextOrder(); order != null; order = warehouse.nextOrder()) {
            System.out.println("\n--- Sifariş " + order.getId() + " ---");
            try {
                OrderResult result = warehouse.processOrder(order);
                results.add(result);
                System.out.println("Uğurlu: " + result.orderId());
            } catch (CriticalSystemFailureException e) {
                System.out.println("KRİTİK XƏTA: " + e.getMessage());
                System.out.println("Əsl səbəb: " + e.getCause().getMessage());
            } catch (InvalidOrderException | WarehouseConnectionException e) {
                System.out.println("Xəta [" + e.getErrorCode() + "]: " + e.getMessage());
            } catch (ProductOutOfStockException e) {
                System.out.println("Stok xətası [" + e.getErrorCode() + "]: " + e.getMessage());
            } finally {
                System.out.println("Sifariş " + order.getId() + " emal edildi, status: " + order.getStatus());
            }
        }

        printReport(warehouse, results);
        saveLogs(warehouse);
        tryFailingLambda();
    }

    private static void printReport(Warehouse warehouse, List<OrderResult> results) {
        System.out.println("\nUğurlu sifariş sayı: " + results.size());

        System.out.println("\nTamamlanmış sifarişlər, tarixə görə (TreeSet):");
        warehouse.getCompletedOrders().forEach(System.out::println);

        System.out.println("\nBütün sifarişlər, statusa və tarixə görə:");
        warehouse.getOrdersByStatusAndDate().forEach(System.out::println);

        System.out.println("\nStoku 5-dən az olan məhsullar:");
        warehouse.printLowStockProducts();

        System.out.println("\nMüştərilərin uğursuz sifariş sayı: " + warehouse.getFailedOrderCounts());

        System.out.println("\nMəhsul axtarışı (Optional):");
        System.out.println("P1: " + warehouse.findProduct("P1").map(Product::getName).orElse("tapılmadı"));
        System.out.println("P99: " + warehouse.findProduct("P99").map(Product::getName).orElse("tapılmadı"));

        System.out.println("\nLog:");
        warehouse.getLogs().forEach(System.out::println);
    }

    private static void saveLogs(Warehouse warehouse) {
        try {
            warehouse.writeLogs(LOG_FILE);
            System.out.println("\nLog fayla yazıldı: " + LOG_FILE);
        } catch (IOException e) {
            System.out.println("\nLog fayla yazılmadı: " + e.getMessage());
        }
    }

    // Checked exception atan lambda
    private static void tryFailingLambda() {
        ConnectionFactory failing = () -> {
            throw new WarehouseConnectionException("Server cavab vermir", "ERR_TIMEOUT",
                    new SocketTimeoutException("Read timed out"));
        };
        System.out.println("\nChecked exception atan lambda:");
        try (WarehouseConnection connection = failing.open()) {
            connection.executeQuery("SELECT 1");
        } catch (WarehouseConnectionException e) {
            System.out.println(e.getErrorCode() + ": " + e.getMessage() + ", səbəb: " + e.getCause().getMessage());
        }
    }

    private static List<Product> createProducts() {
        return List.of(
                new Product("P1", "Noutbuk", 10, 2400),
                new Product("P2", "Telefon", 5, 1500),
                new Product("P3", "Qulaqlıq", 2, 180),
                new Product("P4", "Klaviatura", 30, 90)
        );
    }

    private static List<Order> createTestOrders() {
        LocalDateTime start = LocalDateTime.of(2026, 12, 1, 10, 0);
        return List.of(
                // 1. normal sifariş
                new Order("S1", "C1", Map.of("P1", 1, "P2", 2), start.plusDays(5)),
                // 2. mövcud olmayan məhsul
                new Order("S2", "C2", Map.of("P99", 1), start.plusDays(1)),
                // 3. stok kifayət etmir
                new Order("S3", "C3", Map.of("P3", 10), start.plusDays(2)),
                // 4. bağlantı xətası
                new Order("S4", "C4", Map.of("P1", 1), start.plusDays(3)),
                // 5. eyni müştərinin 3 ardıcıl uğursuz sifarişi
                new Order("S5", "C5", Map.of("P2", 50), start.plusDays(4)),
                new Order("S6", "C5", Map.of("P77", 1), start.plusDays(6)),
                new Order("S7", "C5", Map.of("P3", 100), start.plusDays(7)),
                // 6. S1-dən sonra emal olunur, amma tarixi daha əvvəldir
                new Order("S8", "C1", Map.of("P4", 3), start)
        );
    }
}
