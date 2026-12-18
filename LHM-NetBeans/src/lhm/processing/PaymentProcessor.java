package lhm.processing;

/**
 * The Implementor of the Bridge (Task 4): the contract for collecting a payment.
 * The treatment type is passed as text so that this package does not depend on the treatment package.
 *
 * context PaymentProcessor::processPayment(amount: Real, category: String): Boolean
 * pre PRE-15: amount > 0
 */
public interface PaymentProcessor {

    /** Collects the amount; true when the whole amount has been collected. */
    boolean processPayment(double amount, String category);
}
