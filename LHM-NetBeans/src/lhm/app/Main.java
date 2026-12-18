package lhm.app;

import lhm.billing.Bill;
import lhm.common.TreatmentType;
import lhm.payment.NoUnpaidItemsException;
import lhm.payment.PaymentDetails;
import lhm.payment.PaymentRequest;
import lhm.payment.PaymentSystem;
import lhm.payment.PaymentSystemInterface;
import lhm.treatment.TreatmentCharge;

/**
 * Console demonstration of the use case Process Treatment Payment: it runs the main flow and
 * the alternative flows of Assignment 1 against the seed data. No GUI is required.
 */
public class Main {

    public static void main(String[] args) {
        SeedData data = new SeedData();
        PaymentSystemInterface lhms = data.system;

        heading("Main flow: Omar pays the consultation of course 1002 by card");
        String invoice = PaymentSystem.invoiceId(1002, TreatmentType.CONSULTATION);
        Bill bill = lhms.getInvoice(invoice);
        System.out.printf("Invoice %s: amount due %.2f, paymentId %s%n", bill.getBillId(), bill.getAmountDue(),
                bill.getPaymentId());
        TreatmentCharge payment = lhms.processTreatmentPayment(
                new PaymentRequest(bill.getPaymentId(), PaymentDetails.client(SeedData.VALID_CARD)));
        show(lhms, payment, invoice);

        heading("Flow 2a: nothing left to pay for that consultation");
        try {
            lhms.getInvoice(invoice);
        } catch (NoUnpaidItemsException e) {
            System.out.println("System answer: " + e.getMessage());
        }

        heading("Flow 3a.1: full cover, Amelia pays the operation of course 1001 with policy POL-1001");
        invoice = PaymentSystem.invoiceId(1001, TreatmentType.OPERATION);
        bill = lhms.getInvoice(invoice);
        System.out.printf("Cover approved by the insurer: %.2f of %.2f%n",
                lhms.checkInsuranceCover(bill.getPaymentId(), "POL-1001"), bill.getAmountDue());
        payment = lhms.processTreatmentPayment(
                new PaymentRequest(bill.getPaymentId(), PaymentDetails.insurer("POL-1001", null)));
        show(lhms, payment, invoice);

        heading("Flow 3a.2: co-payment, Omar pays the medicine of course 1002 with policy POL-2002 (80%, 10% medicine surcharge)");
        invoice = PaymentSystem.invoiceId(1002, TreatmentType.MEDICINE);
        bill = lhms.getInvoice(invoice);
        System.out.printf("Cover approved by the insurer: %.2f of %.2f%n",
                lhms.checkInsuranceCover(bill.getPaymentId(), "POL-2002"), bill.getAmountDue());
        payment = lhms.processTreatmentPayment(
                new PaymentRequest(bill.getPaymentId(), PaymentDetails.insurer("POL-2002", SeedData.VALID_CARD)));
        show(lhms, payment, invoice);

        heading("Flow 3a.3: the policy POL-9009 is not active, so the client pays the full amount by card");
        invoice = PaymentSystem.invoiceId(1001, TreatmentType.CONSULTATION);
        bill = lhms.getInvoice(invoice);
        System.out.printf("Cover approved by the insurer: %.2f%n",
                lhms.checkInsuranceCover(bill.getPaymentId(), "POL-9009"));
        payment = lhms.processTreatmentPayment(
                new PaymentRequest(bill.getPaymentId(), PaymentDetails.insurer("POL-9009", SeedData.VALID_CARD)));
        show(lhms, payment, invoice);

        heading("Flow 4a: the balance card is declined, so the claim is cancelled; then the client pays by card");
        invoice = PaymentSystem.invoiceId(1002, TreatmentType.VACCINATION);
        bill = lhms.getInvoice(invoice);
        double claimBefore = data.safeLife.claimedTotal("POL-2002");
        payment = lhms.processTreatmentPayment(new PaymentRequest(bill.getPaymentId(),
                PaymentDetails.insurer("POL-2002", SeedData.DECLINED_CARD)));
        show(lhms, payment, invoice);
        System.out.printf("Claims held by the insurer for POL-2002: before %.2f, after the failure %.2f%n",
                claimBefore, data.safeLife.claimedTotal("POL-2002"));
        payment = lhms.processTreatmentPayment(
                new PaymentRequest(bill.getPaymentId(), PaymentDetails.client(SeedData.VALID_CARD)));
        show(lhms, payment, invoice);

        heading("Flow 3b: the client cancels a payment");
        invoice = PaymentSystem.invoiceId(1001, TreatmentType.MEDICINE);
        bill = lhms.getInvoice(invoice);
        lhms.cancelPayment(bill.getPaymentId());
        System.out.println("Status after cancel: " + lhms.checkPaymentStatus(bill.getPaymentId()));

        heading("Business rule PRE-01: course 1003 has no agreed cost, so no invoice can be produced");
        try {
            lhms.getInvoice(PaymentSystem.invoiceId(1003, TreatmentType.MEDICINE));
        } catch (lhm.ocl.ConstraintViolationException e) {
            System.out.println("Rejected: " + e.getMessage());
        }

        heading("Invariants of the whole system after the run");
        System.out.println("Violated invariants: " + data.system.violatedInvariants());
    }

    private static void show(PaymentSystemInterface lhms, TreatmentCharge payment, String invoice) {
        System.out.printf("Payment %s (%s): status %s%n", payment.getPaymentId(), payment.getCategory(),
                payment.getStatus());
        System.out.println("Receipt: " + (payment.getReceipt() == null ? "none (not approved)" : payment.getReceipt()));
        System.out.printf("Outstanding balance of the bill: %.2f%n", lhms.getOutstandingBalance(invoice));
    }

    private static void heading(String text) {
        System.out.println();
        System.out.println("=== " + text + " ===");
    }
}
