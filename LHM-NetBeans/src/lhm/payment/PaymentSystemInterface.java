package lhm.payment;

import lhm.billing.Bill;
import lhm.treatment.PaymentStatus;
import lhm.treatment.TreatmentCharge;

/**
 * The system operations of the use case Process Treatment Payment (Figure 2 of Assignment 1).
 * Invoice is the class Bill and PaymentResult is the TreatmentCharge (section 2.3 of Assignment 1).
 * The invoiceId has the form "courseId:TREATMENTTYPE", for example "1002:MEDICINE".
 */
public interface PaymentSystemInterface {

    /** Steps 1 and 2: the bill with the amount due of the unpaid items of one treatment type. */
    Bill getInvoice(String invoiceId);

    /** Step 3a: the cover that the Insurer approves for a pending payment (0 if not approved). */
    double checkInsuranceCover(String paymentId, String policyNo);

    /** Steps 3 to 5: pays the pending payment and returns it (with its receipt when approved). */
    TreatmentCharge processTreatmentPayment(PaymentRequest request);

    /** Flow 3b: the client cancels the payment. */
    void cancelPayment(String paymentId);

    /** Step 6: the outstanding balance of the bill. */
    double getOutstandingBalance(String invoiceId);

    /** Step 6: the status of the payment. */
    PaymentStatus checkPaymentStatus(String paymentId);
}
