package lhm.payment;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

import org.junit.Before;
import org.junit.Test;

import lhm.app.SeedData;
import lhm.billing.Bill;
import lhm.common.TreatmentType;

/**
 * Risk R6 of Assignment 1: the reconciliation report matches each claim held by an insurer with a
 * payment record, and lists the claims that have none.
 */
public class ReconciliationTest {

    private SeedData data;
    private PaymentSystem lhms;

    @Before
    public void setUp() {
        data = new SeedData();
        lhms = data.system;
    }

    private void pay(int course, TreatmentType type, PaymentDetails details) {
        Bill bill = lhms.getInvoice(PaymentSystem.invoiceId(course, type));
        lhms.processTreatmentPayment(new PaymentRequest(bill.getPaymentId(), details));
    }

    @Test
    public void noPaymentsGivesAnEmptyReport() {
        assertTrue(lhms.reconciliationReport().isEmpty());
    }

    @Test
    public void everyClaimHasItsPaymentAfterAnApprovedInsuredPayment() {
        pay(1001, TreatmentType.OPERATION, PaymentDetails.insurer("POL-1001", null));
        assertEquals(2000.0, data.safeLife.claimedTotal("POL-1001"), 0.001);
        assertTrue(lhms.reconciliationReport().isEmpty());
    }

    @Test
    public void aClaimCancelledAfterAFailedCardLeavesNothingUnmatched() {
        pay(1002, TreatmentType.CONSULTATION, PaymentDetails.insurer("POL-2002", SeedData.DECLINED_CARD));
        assertTrue(lhms.reconciliationReport().isEmpty());
    }

    @Test
    public void aClaimWithNoPaymentRecordIsReported() {
        data.safeLife.submitClaim("POL-2002", 40);                       // a claim that no payment explains
        assertEquals(1, lhms.reconciliationReport().size());
        assertTrue(lhms.reconciliationReport().get(0).contains("POL-2002"));
        assertTrue(lhms.reconciliationReport().get(0).contains("40.00"));
    }
}
