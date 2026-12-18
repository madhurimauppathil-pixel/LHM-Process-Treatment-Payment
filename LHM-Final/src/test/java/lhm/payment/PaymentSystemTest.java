package lhm.payment;

import static lhm.TestSupport.DELTA;
import static lhm.TestSupport.assertViolates;
import static lhm.TestSupport.setField;
import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;
import static org.junit.Assert.fail;

import java.util.Arrays;

import org.junit.Before;
import org.junit.Test;

import lhm.app.SeedData;
import lhm.billing.Bill;
import lhm.common.TreatmentType;
import lhm.processing.InsurancePayment;
import lhm.processing.PatientPayment;
import lhm.treatment.PaidStatus;
import lhm.treatment.PaymentStatus;
import lhm.treatment.TreatmentCharge;

/**
 * System tests: each test runs a flow of the use case Process Treatment Payment (Assignment 1, Task 1)
 * through PaymentSystemInterface only, with the seed data. The step and flow numbers are those of Task 1.
 */
public class PaymentSystemTest {

    private SeedData data;
    private PaymentSystemInterface lhms;

    @Before
    public void setUp() {
        data = new SeedData();
        lhms = data.system;
    }

    private String invoice(int course, TreatmentType type) {
        return PaymentSystem.invoiceId(course, type);
    }

    private TreatmentCharge pay(Bill bill, PaymentDetails details) {
        return lhms.processTreatmentPayment(new PaymentRequest(bill.getPaymentId(), details));
    }

    // ---- steps 1 and 2: getInvoice ------------------------------------------------------

    @Test
    public void step2_getInvoiceReturnsTheBillWithTheAmountDueAndThePaymentId() {
        Bill bill = lhms.getInvoice(invoice(1002, TreatmentType.CONSULTATION));
        assertEquals(100.0, bill.getAmountDue(), DELTA);
        assertEquals(100.0, bill.getOutstandingBalance(), DELTA);
        assertEquals("P1", bill.getPaymentId());
        assertEquals(PaymentStatus.PENDING, lhms.checkPaymentStatus("P1"));
    }

    @Test
    public void step2_theAmountDueIsTheSumOfTheUnpaidItemsOfOneType() {
        assertEquals(180.0, lhms.getInvoice(invoice(1002, TreatmentType.VACCINATION)).getAmountDue(), DELTA);
        assertEquals(30.0, lhms.getInvoice(invoice(1001, TreatmentType.MEDICINE)).getAmountDue(), DELTA);
        assertEquals(2000.0, lhms.getInvoice(invoice(1001, TreatmentType.OPERATION)).getAmountDue(), DELTA);
    }

    @Test
    public void step2_eachInvoiceGetsItsOwnPaymentId() {
        assertEquals("P1", lhms.getInvoice(invoice(1002, TreatmentType.CONSULTATION)).getPaymentId());
        assertEquals("P2", lhms.getInvoice(invoice(1002, TreatmentType.MEDICINE)).getPaymentId());
    }

    @Test
    public void pre01_noInvoiceWithoutAnAgreedCost() {
        assertViolates("PRE-01", () -> lhms.getInvoice(invoice(1003, TreatmentType.MEDICINE)));
    }

    @Test
    public void pre01_unknownCourse() {
        assertViolates("PRE-01", () -> lhms.getInvoice(invoice(9999, TreatmentType.MEDICINE)));
    }

    @Test
    public void malformedInvoiceIdsAreRejected() {
        for (String bad : new String[] { "1002", "abc:MEDICINE", "1002:SURGERY", "1002:MEDICINE:x" }) {
            try {
                lhms.getInvoice(bad);
                fail("expected IllegalArgumentException for " + bad);
            } catch (IllegalArgumentException expected) {
                // ok
            }
        }
    }

    @Test
    public void flow2a_noUnpaidItemsEndsTheUseCase() {
        Bill bill = lhms.getInvoice(invoice(1002, TreatmentType.CONSULTATION));
        pay(bill, PaymentDetails.client(SeedData.VALID_CARD));
        try {
            lhms.getInvoice(invoice(1002, TreatmentType.CONSULTATION));
            fail("flow 2a expected");
        } catch (NoUnpaidItemsException e) {
            assertEquals("no unpaid items", e.getMessage());
        }
    }

    @Test
    public void flow2a_aTypeThatTheCourseDoesNotHaveHasNoUnpaidItems() {
        try {
            lhms.getInvoice(invoice(1001, TreatmentType.VACCINATION));
            fail("flow 2a expected");
        } catch (NoUnpaidItemsException e) {
            // ok
        }
    }

    // ---- main flow: the client pays by themselves (steps 3 to 6) -------------------------------

    @Test
    public void mainFlow_clientPaysByCard() {
        String inv = invoice(1002, TreatmentType.CONSULTATION);
        Bill bill = lhms.getInvoice(inv);
        TreatmentCharge payment = pay(bill, PaymentDetails.client(SeedData.VALID_CARD));
        assertEquals(PaymentStatus.APPROVED, payment.getStatus());
        assertTrue(payment.getProcessor() instanceof PatientPayment);
        assertEquals("a receipt is issued when approved (5a)", true, payment.getReceipt().contains("100.00"));
        assertEquals(0.0, lhms.getOutstandingBalance(inv), DELTA);                    // step 6
        assertEquals(PaymentStatus.APPROVED, lhms.checkPaymentStatus(bill.getPaymentId()));
        assertFalse(data.course1002.hasUnpaidItems(TreatmentType.CONSULTATION));
        assertEquals(PaidStatus.PARTLY_PAID, data.course1002.getPaymentStatus());
        assertTrue(bill.isSettled());
    }

    @Test
    public void mainFlow_whenEveryTypeIsPaidTheCourseIsPaid() {
        for (TreatmentType type : new TreatmentType[] { TreatmentType.VACCINATION, TreatmentType.CONSULTATION,
                TreatmentType.MEDICINE }) {
            pay(lhms.getInvoice(invoice(1002, type)), PaymentDetails.client(SeedData.VALID_CARD));
        }
        assertEquals(PaidStatus.PAID, data.course1002.getPaymentStatus());
        assertTrue(lhms.getOutstandingBalance(invoice(1002, TreatmentType.MEDICINE)) == 0);
    }

    @Test
    public void flow4a_declinedCardGivesNoReceiptAndLeavesTheItemsUnpaid() {
        String inv = invoice(1002, TreatmentType.CONSULTATION);
        Bill bill = lhms.getInvoice(inv);
        TreatmentCharge payment = pay(bill, PaymentDetails.client(SeedData.DECLINED_CARD));
        assertEquals(PaymentStatus.DECLINED, payment.getStatus());
        assertNull(payment.getReceipt());
        assertEquals(100.0, lhms.getOutstandingBalance(inv), DELTA);
        assertTrue(data.course1002.hasUnpaidItems(TreatmentType.CONSULTATION));
    }

    @Test
    public void flow4a_theClientMayTryAnotherCardForTheSamePayment() {
        Bill bill = lhms.getInvoice(invoice(1002, TreatmentType.CONSULTATION));
        pay(bill, PaymentDetails.client(SeedData.DECLINED_CARD));
        TreatmentCharge second = pay(bill, PaymentDetails.client(SeedData.VALID_CARD));
        assertEquals(PaymentStatus.APPROVED, second.getStatus());
        assertEquals(bill.getPaymentId(), second.getPaymentId());
    }

    // ---- flow 3a: insurance ---------------------------------------------------------------------

    @Test
    public void flow3a_checkInsuranceCoverReturnsTheApprovedCoverAndChangesNothing() {
        Bill bill = lhms.getInvoice(invoice(1002, TreatmentType.MEDICINE));
        assertEquals(17.6, lhms.checkInsuranceCover(bill.getPaymentId(), "POL-2002"), DELTA);
        assertEquals(PaymentStatus.PENDING, lhms.checkPaymentStatus(bill.getPaymentId()));
        assertEquals(0.0, data.safeLife.claimedTotal("POL-2002"), DELTA);
    }

    @Test
    public void flow3a_coverIsZeroForUnknownInactiveOrForeignPolicies() {
        Bill bill = lhms.getInvoice(invoice(1002, TreatmentType.MEDICINE));
        assertEquals(0.0, lhms.checkInsuranceCover(bill.getPaymentId(), "POL-404"), DELTA);
        assertEquals(0.0, lhms.checkInsuranceCover(bill.getPaymentId(), "POL-1001"), DELTA);   // Amelia's policy
        Bill ameliasBill = lhms.getInvoice(invoice(1001, TreatmentType.CONSULTATION));
        assertEquals(0.0, lhms.checkInsuranceCover(ameliasBill.getPaymentId(), "POL-9009"), DELTA);  // not active
    }

    @Test
    public void flow3a_checkInsuranceCoverNeedsAPendingPayment() {
        Bill bill = lhms.getInvoice(invoice(1002, TreatmentType.CONSULTATION));
        pay(bill, PaymentDetails.client(SeedData.VALID_CARD));
        assertViolates("PRE-02", () -> lhms.checkInsuranceCover(bill.getPaymentId(), "POL-2002"));
    }

    @Test
    public void flow3a1_fullCoverTheInsurerPaysEverything() {
        String inv = invoice(1001, TreatmentType.OPERATION);
        Bill bill = lhms.getInvoice(inv);
        TreatmentCharge payment = pay(bill, PaymentDetails.insurer("POL-1001", null));
        assertEquals(PaymentStatus.APPROVED, payment.getStatus());
        InsurancePayment processor = (InsurancePayment) payment.getProcessor();
        assertEquals(2000.0, processor.getClaimedAmount(), DELTA);
        assertEquals(0.0, processor.getClientAmount(), DELTA);
        assertEquals(2000.0, data.safeLife.claimedTotal("POL-1001"), DELTA);
        assertEquals(0.0, lhms.getOutstandingBalance(inv), DELTA);
    }

    @Test
    public void flow3a2_coPaymentTheInsurerAndTheClientShare() {
        String inv = invoice(1002, TreatmentType.MEDICINE);
        Bill bill = lhms.getInvoice(inv);
        TreatmentCharge payment = pay(bill, PaymentDetails.insurer("POL-2002", SeedData.VALID_CARD));
        InsurancePayment processor = (InsurancePayment) payment.getProcessor();
        assertEquals(PaymentStatus.APPROVED, payment.getStatus());
        assertEquals(17.6, processor.getClaimedAmount(), DELTA);
        assertEquals(2.4, processor.getClientAmount(), DELTA);
        assertEquals(17.6, data.safeLife.claimedTotal("POL-2002"), DELTA);
        assertEquals(0.0, lhms.getOutstandingBalance(inv), DELTA);
    }

    @Test
    public void flow3a3_inactivePolicyTheClientPaysTheFullAmount() {
        Bill bill = lhms.getInvoice(invoice(1001, TreatmentType.CONSULTATION));
        TreatmentCharge payment = pay(bill, PaymentDetails.insurer("POL-9009", SeedData.VALID_CARD));
        InsurancePayment processor = (InsurancePayment) payment.getProcessor();
        assertEquals(PaymentStatus.APPROVED, payment.getStatus());
        assertEquals(0.0, processor.getClaimedAmount(), DELTA);
        assertEquals(150.0, processor.getClientAmount(), DELTA);
        assertEquals(0.0, data.careFirst.claimedTotal("POL-9009"), DELTA);
    }

    @Test
    public void flow3a3_coverAboveTheInsurersLimitIsRejectedAndTheClientPays() {
        Bill bill = lhms.getInvoice(invoice(1004, TreatmentType.OPERATION));
        assertEquals(12600.0, bill.getAmountDue(), DELTA);
        assertEquals(0.0, lhms.checkInsuranceCover(bill.getPaymentId(), "POL-1001"), DELTA);
        TreatmentCharge payment = pay(bill, PaymentDetails.insurer("POL-1001", SeedData.VALID_CARD));
        assertEquals(PaymentStatus.APPROVED, payment.getStatus());
        assertEquals(0.0, data.safeLife.claimedTotal("POL-1001"), DELTA);
        assertEquals(12600.0, ((InsurancePayment) payment.getProcessor()).getClientAmount(), DELTA);
    }

    @Test
    public void flow4a_balanceNotPaidTheClaimIsCancelledAndThePaymentIsDeclined() {
        String inv = invoice(1002, TreatmentType.VACCINATION);
        Bill bill = lhms.getInvoice(inv);
        TreatmentCharge payment = pay(bill, PaymentDetails.insurer("POL-2002", SeedData.DECLINED_CARD));
        assertEquals(PaymentStatus.DECLINED, payment.getStatus());
        assertNull(payment.getReceipt());
        assertEquals(0.0, data.safeLife.claimedTotal("POL-2002"), DELTA);        // the claim was cancelled
        assertEquals(180.0, lhms.getOutstandingBalance(inv), DELTA);
        assertTrue(data.course1002.hasUnpaidItems(TreatmentType.VACCINATION));
    }

    @Test
    public void flow4a_afterTheFailureTheClientCanPayWithAnotherMechanism() {
        Bill bill = lhms.getInvoice(invoice(1002, TreatmentType.VACCINATION));
        pay(bill, PaymentDetails.insurer("POL-2002", SeedData.DECLINED_CARD));
        TreatmentCharge payment = pay(bill, PaymentDetails.client(SeedData.VALID_CARD));
        assertEquals(PaymentStatus.APPROVED, payment.getStatus());
        assertTrue(payment.getProcessor() instanceof PatientPayment);
    }

    @Test
    public void pre04_aPolicyOfAnotherPatientCannotBeUsed() {
        Bill bill = lhms.getInvoice(invoice(1002, TreatmentType.MEDICINE));
        assertViolates("PRE-04", () -> pay(bill, PaymentDetails.insurer("POL-1001", SeedData.VALID_CARD)));
    }

    // ---- flow 3b: cancel ---------------------------------------------------------------------------

    @Test
    public void flow3b_cancelPayment() {
        Bill bill = lhms.getInvoice(invoice(1001, TreatmentType.MEDICINE));
        lhms.cancelPayment(bill.getPaymentId());
        assertEquals(PaymentStatus.CANCELLED, lhms.checkPaymentStatus(bill.getPaymentId()));
        assertViolates("PRE-03", () -> pay(bill, PaymentDetails.client(SeedData.VALID_CARD)));
        assertTrue(data.course1001.hasUnpaidItems(TreatmentType.MEDICINE));
    }

    @Test
    public void flow3b_anApprovedPaymentCannotBeCancelled() {
        Bill bill = lhms.getInvoice(invoice(1002, TreatmentType.CONSULTATION));
        pay(bill, PaymentDetails.client(SeedData.VALID_CARD));
        assertViolates("PRE-05", () -> lhms.cancelPayment(bill.getPaymentId()));
    }

    // ---- step 6 and the remaining preconditions ------------------------------------------------------

    @Test
    public void step6_outstandingBalanceBeforeAndAfterPayment() {
        String inv = invoice(1002, TreatmentType.CONSULTATION);
        assertViolates("PRE-06", () -> lhms.getOutstandingBalance(inv));              // no bill yet
        Bill bill = lhms.getInvoice(inv);
        assertEquals(100.0, lhms.getOutstandingBalance(inv), DELTA);
        pay(bill, PaymentDetails.client(SeedData.VALID_CARD));
        assertEquals(0.0, lhms.getOutstandingBalance(inv), DELTA);
    }

    @Test
    public void pre07_unknownPaymentId() {
        assertViolates("PRE-07", () -> lhms.checkPaymentStatus("P404"));
        assertViolates("PRE-07", () -> lhms.cancelPayment("P404"));
        assertViolates("PRE-07", () -> lhms.checkInsuranceCover("P404", "POL-1001"));
        assertViolates("PRE-07", () -> lhms.processTreatmentPayment(
                new PaymentRequest("P404", PaymentDetails.client(SeedData.VALID_CARD))));
    }

    @Test
    public void pre03_aPaymentCannotBePaidTwice() {
        Bill bill = lhms.getInvoice(invoice(1002, TreatmentType.CONSULTATION));
        pay(bill, PaymentDetails.client(SeedData.VALID_CARD));
        assertViolates("PRE-03", () -> pay(bill, PaymentDetails.client(SeedData.VALID_CARD)));
    }

    @Test
    public void pre03_twoInvoicesOfTheSameTypeCannotBothBePaid() {
        Bill first = lhms.getInvoice(invoice(1002, TreatmentType.CONSULTATION));
        String firstId = first.getPaymentId();
        Bill second = lhms.getInvoice(invoice(1002, TreatmentType.CONSULTATION));
        String secondId = second.getPaymentId();
        assertFalse(firstId.equals(secondId));
        lhms.processTreatmentPayment(new PaymentRequest(firstId, PaymentDetails.client(SeedData.VALID_CARD)));
        assertViolates("PRE-03", () -> lhms.processTreatmentPayment(
                new PaymentRequest(secondId, PaymentDetails.client(SeedData.VALID_CARD))));
    }

    @Test
    public void itemsAddedAfterAPaymentCanBeInvoicedAndPaidSeparately() {
        Bill bill = lhms.getInvoice(invoice(1001, TreatmentType.MEDICINE));
        pay(bill, PaymentDetails.client(SeedData.VALID_CARD));
        data.course1001.addItem(new lhm.treatment.Medicine("ME-7", "Vitamin D", 0.10, 100));
        Bill again = lhms.getInvoice(invoice(1001, TreatmentType.MEDICINE));
        assertEquals(10.0, again.getOutstandingBalance(), DELTA);
        assertEquals(40.0, again.getAmountDue(), DELTA);                   // 30 paid earlier + 10 due now
        pay(again, PaymentDetails.client(SeedData.VALID_CARD));
        assertTrue(again.isSettled());
        assertEquals(Arrays.asList(30.0, 10.0), again.getPayments());
    }

    // ---- invariants of the whole system -------------------------------------------------------------------

    @Test
    public void theSeedDataSatisfiesEveryInvariant() {
        assertEquals(java.util.Collections.emptyList(), data.system.violatedInvariants());
    }

    @Test
    public void invariantsStillHoldAfterAllFlowsHaveRun() {
        pay(lhms.getInvoice(invoice(1002, TreatmentType.CONSULTATION)), PaymentDetails.client(SeedData.VALID_CARD));
        pay(lhms.getInvoice(invoice(1001, TreatmentType.OPERATION)), PaymentDetails.insurer("POL-1001", null));
        pay(lhms.getInvoice(invoice(1002, TreatmentType.MEDICINE)),
                PaymentDetails.insurer("POL-2002", SeedData.VALID_CARD));
        pay(lhms.getInvoice(invoice(1002, TreatmentType.VACCINATION)),
                PaymentDetails.insurer("POL-2002", SeedData.DECLINED_CARD));
        lhms.cancelPayment(lhms.getInvoice(invoice(1001, TreatmentType.MEDICINE)).getPaymentId());
        assertEquals(java.util.Collections.emptyList(), data.system.violatedInvariants());
    }

    @Test
    public void inv16_duplicatePaymentIdsAreFound() {
        Bill a = lhms.getInvoice(invoice(1002, TreatmentType.CONSULTATION));
        lhms.getInvoice(invoice(1002, TreatmentType.MEDICINE));
        TreatmentCharge second = data.system.getPayments().get(1);
        setField(second, "paymentId", a.getPaymentId());
        assertTrue(data.system.violatedInvariants().contains("INV-16"));
    }

    @Test
    public void inv15_paymentDetailsNeedTheDataOfTheirPayerType() {
        assertViolates("INV-15", () -> new PaymentDetails(PayerType.INSURER, "", "4111111111111111"));
        assertViolates("INV-15", () -> new PaymentDetails(PayerType.CLIENT, null, null));
        assertViolates("INV-15", () -> PaymentDetails.client(" "));
    }

    @Test
    public void inv14_aPatientCannotHoldTwoPoliciesWithTheSameNumber() {
        setField(data.amelia, "policies", new java.util.ArrayList<lhm.insurance.InsurancePolicy>(
                Arrays.asList(data.policy1001, data.policy1001)));
        assertTrue(data.amelia.violatedInvariants().contains("INV-14"));
        assertTrue(data.system.violatedInvariants().contains("INV-14"));
    }
}
