package az.iktex.warehouse.exception;

public class ProductOutOfStockException extends WarehouseException {

    public ProductOutOfStockException(String message, String errorCode) {
        super(message, errorCode);
    }
}
