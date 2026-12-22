package az.iktex.warehouse.model;

import java.time.LocalDateTime;
import java.util.LinkedHashMap;
import java.util.Map;

public class Order {

    private final String id;
    private final String customerId;
    private final Map<String, Integer> items; // productId -> miqdar
    private final LocalDateTime createdAt;
    private OrderStatus status = OrderStatus.PENDING;

    public Order(String id, String customerId, Map<String, Integer> items, LocalDateTime createdAt) {
        this.id = id;
        this.customerId = customerId;
        this.items = new LinkedHashMap<>(items);
        this.createdAt = createdAt;
    }

    public String getId() {
        return id;
    }

    public String getCustomerId() {
        return customerId;
    }

    public Map<String, Integer> getItems() {
        return items;
    }

    public LocalDateTime getCreatedAt() {
        return createdAt;
    }

    public OrderStatus getStatus() {
        return status;
    }

    public void setStatus(OrderStatus status) {
        this.status = status;
    }

    @Override
    public String toString() {
        return id + " [" + status + ", " + createdAt + ", müştəri " + customerId + "]";
    }
}
