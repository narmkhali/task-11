package az.iktex.warehouse.exception;

public class InvalidOrderException extends WarehouseException {

    public InvalidOrderException(String message, String errorCode) {
        super(message, errorCode);
    }
}
