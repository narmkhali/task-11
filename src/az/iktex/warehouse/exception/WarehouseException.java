package az.iktex.warehouse.exception;

import java.time.LocalDateTime;

public abstract class WarehouseException extends Exception {

    private final String errorCode;
    private final LocalDateTime timestamp;

    protected WarehouseException(String message, String errorCode) {
        this(message, errorCode, null);
    }

    // cause saxlanılır ki, ilkin xəta itməsin (exception chaining)
    protected WarehouseException(String message, String errorCode, Throwable cause) {
        super(message, cause);
        this.errorCode = errorCode;
        this.timestamp = LocalDateTime.now();
    }

    public String getErrorCode() {
        return errorCode;
    }

    public LocalDateTime getTimestamp() {
        return timestamp;
    }
}
