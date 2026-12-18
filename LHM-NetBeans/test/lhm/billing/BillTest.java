package lhm.billing;

import static lhm.TestSupport.DELTA;
import static lhm.TestSupport.assertViolates;
import static lhm.TestSupport.setField;
import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import org.junit.Before;
import org.junit.Test;

import lhm.common.TreatmentType;

/** Unit tests of Bill. Rules derived from the OCL of section 2.2; INV-08, INV-09, PRE-09, PRE-10. */
public class BillTest {

    private Bill bill;

    @Before
    public void setUp() {
        bill = new Bill("B1-MEDICINE", TreatmentType.MEDICINE);
    }

    @Test
    public void aNewBillHasNothingDue() {
        assertEquals(0.0, bill.getAmountDue(), DELTA);
        assertEquals(0.0, bill.getOutstandingBalance(), DELTA);
        assertTrue(bill.getPayments().isEmpty());
    }

    @Test
    public void calculateAmountDueSetsAmountDueAndBalance() {
        bill.calculateAmountDue(150.0);
        assertEquals(150.0, bill.getAmountDue(), DELTA);
        assertEquals(150.0, bill.getOutstandingBalance(), DELTA);
        assertFalse(bill.isSettled());
    }

    @Test
    public void recordPaymentReducesTheBalance() {
        bill.calculateAmountDue(150.0);
        bill.recordPayment(100.0);
        assertEquals(50.0, bill.getOutstandingBalance(), DELTA);
        assertEquals(1, bill.getPayments().size());
        assertFalse(bill.isSettled());
    }

    @Test
    public void theBillIsSettledWhenTheBalanceIsZero() {
        bill.calculateAmountDue(150.0);
        bill.recordPayment(150.0);
        assertEquals(0.0, bill.getOutstandingBalance(), DELTA);
        assertTrue(bill.isSettled());
    }

    @Test
    public void invariantsHoldAfterEveryOperation() {
        bill.calculateAmountDue(150.0);
        assertTrue(bill.violatedInvariants().isEmpty());
        bill.recordPayment(60.0);
        assertTrue(bill.violatedInvariants().isEmpty());
        bill.recordPayment(90.0);
        assertTrue(bill.violatedInvariants().isEmpty());
    }

    @Test
    public void paymentsMustBePositiveAndNotAboveTheBalance() {
        bill.calculateAmountDue(150.0);
        assertViolates("PRE-10", () -> bill.recordPayment(0));
        assertViolates("PRE-10", () -> bill.recordPayment(-5));
        assertViolates("PRE-10", () -> bill.recordPayment(150.01));
    }

    @Test
    public void theAmountDueMustBePositive() {
        assertViolates("PRE-09", () -> bill.calculateAmountDue(0));
        assertViolates("PRE-09", () -> bill.calculateAmountDue(-1));
    }

    @Test
    public void newItemsAfterAPaymentKeepEarlierPaymentsInTheBill() {
        bill.calculateAmountDue(100.0);
        bill.recordPayment(100.0);
        bill.calculateAmountDue(30.0);                       // new unpaid items of the same type
        assertEquals(130.0, bill.getAmountDue(), DELTA);
        assertEquals(30.0, bill.getOutstandingBalance(), DELTA);
        assertTrue(bill.violatedInvariants().isEmpty());
    }

    @Test
    public void invariantsFindACorruptedBill() {
        bill.calculateAmountDue(150.0);
        setField(bill, "outstandingBalance", 20.0);          // no longer amountDue - payments
        assertTrue(bill.violatedInvariants().contains("INV-08"));
        setField(bill, "outstandingBalance", -1.0);
        assertTrue(bill.violatedInvariants().contains("INV-09"));
    }

    @Test
    public void theBillCarriesThePaymentIdOfItsInvoice() {
        bill.setPaymentId("P7");
        assertEquals("P7", bill.getPaymentId());
        assertEquals(TreatmentType.MEDICINE, bill.getTreatmentType());
        assertEquals("B1-MEDICINE", bill.getBillId());
    }
}
