package az.iktex.warehouse.exception;

// Unchecked: bu xətadan sonra çağıran tərəf işi bərpa edə bilməz, ona görə catch məcburi deyil
public class CriticalSystemFailureException extends RuntimeException {

    public CriticalSystemFailureException(String message, Throwable cause) {
        super(message, cause);
    }
}
