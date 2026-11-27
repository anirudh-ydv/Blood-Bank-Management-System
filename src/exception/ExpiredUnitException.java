package exception;

/** Thrown when an expired blood unit is added or issued. */
public class ExpiredUnitException extends Exception {
    private static final long serialVersionUID = 1L;

    public ExpiredUnitException(String message) {
        super(message);
    }
}
