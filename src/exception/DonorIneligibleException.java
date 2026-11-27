package exception;

/** Thrown when a donor fails eligibility rules. */
public class DonorIneligibleException extends Exception {
    private static final long serialVersionUID = 1L;

    public DonorIneligibleException(String message) {
        super(message);
    }
}
