package lhm.payment;

/** The request of processTreatmentPayment: the paymentId of the invoice and the payment details. */
public class PaymentRequest {

    private final String paymentId;
    private final PaymentDetails details;

    public PaymentRequest(String paymentId, PaymentDetails details) {
        this.paymentId = paymentId;
        this.details = details;
    }

    public String getPaymentId() {
        return paymentId;
    }

    public PaymentDetails getDetails() {
        return details;
    }
}
