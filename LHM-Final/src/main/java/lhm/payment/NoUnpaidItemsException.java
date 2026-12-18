package lhm.payment;

/**
 * Flow 2a of the use case: the course has no unpaid items of the chosen type, so the system
 * answers "no unpaid items" and the use case ends (message 5 of Figure 3). It is not a
 * constraint violation: it is a normal alternative outcome.
 */
public class NoUnpaidItemsException extends RuntimeException {

    private static final long serialVersionUID = 1L;

    public NoUnpaidItemsException(String message) {
        super(message);
    }
}
