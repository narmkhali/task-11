package az.iktex.warehouse.model;

public record OrderResult(String orderId, boolean success, String errorMessage) {
}
