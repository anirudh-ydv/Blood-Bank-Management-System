package exception;

/** Thrown when stock cannot satisfy a request. */
public class InsufficientStockException extends Exception {
    private static final long serialVersionUID = 1L;

    public InsufficientStockException(String message) {
        super(message);
    }
}
