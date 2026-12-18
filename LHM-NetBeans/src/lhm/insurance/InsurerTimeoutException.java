package lhm.insurance;

/**
 * The external Insurer did not answer in time (risk R1 of Assignment 1). The payment processor
 * retries the call a limited number of times and then falls back to payment by the client.
 */
public class InsurerTimeoutException extends RuntimeException {

    private static final long serialVersionUID = 1L;

    public InsurerTimeoutException(String operation) {
        super("The insurer did not answer " + operation + " in time");
    }
}
