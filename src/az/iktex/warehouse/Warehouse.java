package az.iktex.warehouse;

import az.iktex.warehouse.exception.CriticalSystemFailureException;
import az.iktex.warehouse.exception.InvalidOrderException;
import az.iktex.warehouse.exception.ProductOutOfStockException;
import az.iktex.warehouse.exception.WarehouseConnectionException;
import az.iktex.warehouse.exception.WarehouseException;
import az.iktex.warehouse.model.Order;
import az.iktex.warehouse.model.OrderResult;
import az.iktex.warehouse.model.OrderStatus;
import az.iktex.warehouse.model.Product;

import java.io.BufferedWriter;
import java.io.FileWriter;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.PriorityQueue;
import java.util.Queue;
import java.util.SortedSet;
import java.util.TreeSet;

public class Warehouse {

    private static final int CRITICAL_FAILURE_COUNT = 3;
    private static final int LOW_STOCK_LIMIT = 5;

    private final ConnectionFactory connectionFactory;

    private final Map<String, Product> products = new HashMap<>();
    private final Queue<Order> pendingOrders = new ArrayDeque<>();
    // id əlavə olunub, yoxsa TreeSet eyni tarixli iki sifarişi eyni sayıb birini atardı
    private final TreeSet<Order> completedOrders = new TreeSet<>(
            Comparator.comparing(Order::getCreatedAt).thenComparing(Order::getId));
    private final List<Order> processedOrders = new ArrayList<>();
    private final List<String> logs = new ArrayList<>();
    private final PriorityQueue<Product> productsByStock = new PriorityQueue<>(
            Comparator.comparingInt(Product::getStock));
    // statistika: müştərinin bütün uğursuz sifarişləri
    private final Map<String, Integer> failedOrderCounts = new HashMap<>();
    // ardıcıl xətalar: uğurlu sifarişdən sonra sıfırlanır
    private final Map<String, Integer> consecutiveFailures = new HashMap<>();

    public Warehouse() {
        this(WarehouseConnection::new);
    }

    public Warehouse(ConnectionFactory connectionFactory) {
        this.connectionFactory = connectionFactory;
    }

    public void addProduct(Product product) {
        Product previous = products.put(product.getId(), product);
        if (previous != null) {
            productsByStock.remove(previous);
        }
        productsByStock.add(product);
    }

    public Optional<Product> findProduct(String id) {
        return Optional.ofNullable(products.get(id));
    }

    public void addOrder(Order order) {
        pendingOrders.offer(order);
    }

    // Növbə boşdursa, null qaytarır
    public Order nextOrder() {
        return pendingOrders.poll();
    }

    public OrderResult processOrder(Order order) throws InvalidOrderException,
            ProductOutOfStockException, WarehouseConnectionException {
        order.setStatus(OrderStatus.PROCESSING);
        OrderStatus finalStatus = OrderStatus.FAILED;
        String outcome = "gözlənilməz xəta";

        try (WarehouseConnection connection = connectionFactory.open()) {
            // əvvəl hamısı yoxlanılır, stok yalnız sonra azalır: yarımçıq sifariş qalmır
            checkItems(order);
            connection.executeQuery("UPDATE products (sifariş " + order.getId() + ")");
            decreaseStock(order);

            consecutiveFailures.remove(order.getCustomerId());
            finalStatus = OrderStatus.COMPLETED;
            outcome = "uğurla tamamlandı";
            return new OrderResult(order.getId(), true, null);
        } catch (ProductOutOfStockException e) {
            outcome = describe(e);
            registerFailure(order.getCustomerId(), e);
            throw e;
        } catch (InvalidOrderException | WarehouseConnectionException e) {
            outcome = describe(e);
            registerFailure(order.getCustomerId(), e);
            throw e;
        } finally {
            order.setStatus(finalStatus);
            processedOrders.add(order);
            if (finalStatus == OrderStatus.COMPLETED) {
                completedOrders.add(order);
            }
            logs.add("Sifariş " + order.getId() + " [" + finalStatus + "]: " + outcome);
        }
    }

    private void checkItems(Order order) throws InvalidOrderException, ProductOutOfStockException {
        if (order.getItems().isEmpty()) {
            throw new InvalidOrderException("Sifariş boşdur: " + order.getId(), "ERR_EMPTY");
        }
        for (Map.Entry<String, Integer> entry : order.getItems().entrySet()) {
            Product product = findProduct(entry.getKey())
                    .orElseThrow(() -> new InvalidOrderException(
                            "Məhsul tapılmadı: " + entry.getKey(), "ERR_404"));
            if (entry.getValue() <= 0) {
                throw new InvalidOrderException("Miqdar müsbət olmalıdır: " + product.getName(), "ERR_QUANTITY");
            }
            if (product.getStock() < entry.getValue()) {
                throw new ProductOutOfStockException("Stok kifayət etmir: " + product.getName()
                        + " (lazımdır " + entry.getValue() + ", var " + product.getStock() + ")", "ERR_STOCK");
            }
        }
    }

    private void decreaseStock(Order order) {
        for (Map.Entry<String, Integer> entry : order.getItems().entrySet()) {
            Product product = products.get(entry.getKey());
            // PriorityQueue içindəki obyekt dəyişəndə yerini özü yeniləmir, ona görə çıxarıb yenidən salırıq
            productsByStock.remove(product);
            product.decreaseStock(entry.getValue());
            productsByStock.add(product);
        }
    }

    // Müştərinin 3-cü ardıcıl xətası kritik sayılır, əsl səbəb cause kimi saxlanılır
    private void registerFailure(String customerId, WarehouseException cause) {
        failedOrderCounts.merge(customerId, 1, Integer::sum);
        int failures = consecutiveFailures.merge(customerId, 1, Integer::sum);
        if (failures >= CRITICAL_FAILURE_COUNT) {
            logs.add("KRİTİK: müştəri " + customerId + ", ardıcıl xəta sayı " + failures);
            throw new CriticalSystemFailureException(
                    "Müştəri üçün kritik xəta həddi aşıldı: " + customerId, cause);
        }
    }

    private String describe(WarehouseException e) {
        return e.getErrorCode() + " - " + e.getMessage();
    }

    public void printLowStockProducts() {
        // poll elementi növbədən silir, ona görə kopya ilə işləyirik
        PriorityQueue<Product> queue = new PriorityQueue<>(productsByStock);
        while (!queue.isEmpty() && queue.peek().getStock() < LOW_STOCK_LIMIT) {
            System.out.println(queue.poll());
        }
    }

    public List<Order> getOrdersByStatusAndDate() {
        return processedOrders.stream()
                .sorted(Comparator.comparing(Order::getStatus).thenComparing(Order::getCreatedAt))
                .toList();
    }

    public void writeLogs(String fileName) throws IOException {
        try (BufferedWriter writer = new BufferedWriter(new FileWriter(fileName, StandardCharsets.UTF_8))) {
            for (String log : logs) {
                writer.write(log);
                writer.newLine();
            }
        }
    }

    public SortedSet<Order> getCompletedOrders() {
        return Collections.unmodifiableSortedSet(completedOrders);
    }

    public List<String> getLogs() {
        return Collections.unmodifiableList(logs);
    }

    public Map<String, Integer> getFailedOrderCounts() {
        return Collections.unmodifiableMap(failedOrderCounts);
    }
}
