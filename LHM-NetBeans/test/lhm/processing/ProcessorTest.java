package lhm.processing;

import static lhm.TestSupport.DELTA;
import static lhm.TestSupport.assertViolates;
import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import java.util.Arrays;

import org.junit.Before;
import org.junit.Test;

import lhm.TestSupport.FakeInsurer;
import lhm.insurance.InsurancePolicy;
import lhm.insurance.Insurer;

/**
 * Unit tests of the two concrete implementors of the Bridge: PatientPayment and InsurancePayment.
 * The Insurer is replaced by a FakeInsurer so that the calls to InsurerInterface can be checked.
 */
public class ProcessorTest {

    private static final String CARD = "4111111111111111";

    private FakeInsurer insurer;
    private InsurancePolicy policy;

    @Before
    public void setUp() {
        insurer = new FakeInsurer();
        // a policy needs a real Insurer only for registration; the payments talk to the fake
        policy = new InsurancePolicy("POL-1", "PT-1", new Insurer("INS-9", "x"), 80, 0, 0);
    }

    // ---- PatientPayment -------------------------------------------------------------

    @Test
    public void validCardPaysTheAmount() {
        assertTrue(new PatientPayment(CARD).processPayment(100, "CONSULTATION"));
        assertEquals("1111", new PatientPayment(CARD).getCardLastFour());   // only the last four digits are kept (R5)
        // a card number typed in groups, with spaces or dashes, is the same card
        assertTrue(new PatientPayment("4111 1111 1111 1111").processPayment(100, "CONSULTATION"));
        assertTrue(new PatientPayment("4111-1111-1111-1111").processPayment(100, "CONSULTATION"));
        assertEquals("1111", new PatientPayment("4111 1111 1111 1111").getCardLastFour());
    }

    @Test
    public void declinedShortAndMissingCardsFail() {
        assertFalse(new PatientPayment(PatientPayment.DECLINED_CARD).processPayment(100, "CONSULTATION"));
        assertFalse(new PatientPayment("4000 0000 0000 0002").processPayment(100, "CONSULTATION"));
        assertFalse(new PatientPayment("1234").processPayment(100, "CONSULTATION"));
        assertFalse(new PatientPayment("41111111111111ab").processPayment(100, "CONSULTATION"));
        assertFalse(new PatientPayment(null).processPayment(100, "CONSULTATION"));
    }

    @Test
    public void bothProcessorsRejectAnAmountThatIsNotPositive() {
        assertViolates("PRE-15", () -> new PatientPayment(CARD).processPayment(0, "MEDICINE"));
        assertViolates("PRE-15", () -> new InsurancePayment(policy, insurer, CARD).processPayment(-1, "MEDICINE"));
    }

    // ---- InsurancePayment -----------------------------------------------------------------

    @Test
    public void coverApprovedAndBalanceCharged() {
        InsurancePayment payment = new InsurancePayment(policy, insurer, CARD);
        assertTrue(payment.processPayment(100, "OPERATION"));                    // 80 claimed, 20 by card
        assertEquals(80.0, payment.getClaimedAmount(), DELTA);
        assertEquals(20.0, payment.getClientAmount(), DELTA);
        assertEquals(Arrays.asList("verifyCover(POL-1,80.00)", "submitClaim(POL-1,80.00)"), insurer.calls);
    }

    @Test
    public void fullCoverNeedsNoCard() {
        InsurancePolicy full = new InsurancePolicy("POL-2", "PT-1", new Insurer("INS-9", "x"), 100, 0, 0);
        InsurancePayment payment = new InsurancePayment(full, insurer, null);
        assertTrue(payment.processPayment(100, "OPERATION"));
        assertEquals(100.0, payment.getClaimedAmount(), DELTA);
        assertEquals(0.0, payment.getClientAmount(), DELTA);
    }

    @Test
    public void rejectedCoverMeansTheClientPaysEverything() {
        insurer.approveCover = false;
        InsurancePayment payment = new InsurancePayment(policy, insurer, CARD);
        assertTrue(payment.processPayment(100, "OPERATION"));
        assertEquals(0.0, payment.getClaimedAmount(), DELTA);
        assertEquals(100.0, payment.getClientAmount(), DELTA);
        assertEquals(Arrays.asList("verifyCover(POL-1,80.00)"), insurer.calls);       // no claim was submitted
    }

    @Test
    public void claimNotAcceptedMeansTheClientPaysEverything() {
        insurer.acceptClaim = false;
        InsurancePayment payment = new InsurancePayment(policy, insurer, CARD);
        assertTrue(payment.processPayment(100, "OPERATION"));
        assertEquals(100.0, payment.getClientAmount(), DELTA);
        assertEquals(0.0, payment.getClaimedAmount(), DELTA);
    }

    @Test
    public void claimIsCancelledWhenTheBalanceCannotBeCharged() {
        InsurancePayment payment = new InsurancePayment(policy, insurer, PatientPayment.DECLINED_CARD);
        assertFalse(payment.processPayment(100, "OPERATION"));
        assertEquals(0.0, payment.getClaimedAmount(), DELTA);                    // POST-18
        assertEquals(Arrays.asList("verifyCover(POL-1,80.00)", "submitClaim(POL-1,80.00)",
                "cancelClaim(POL-1,80.00)"), insurer.calls);
    }

    @Test
    public void insuredClientWhoseCoverIsRejectedAndCardFailsIsDeclined() {
        insurer.approveCover = false;
        InsurancePayment payment = new InsurancePayment(policy, insurer, PatientPayment.DECLINED_CARD);
        assertFalse(payment.processPayment(100, "OPERATION"));
        assertEquals(0.0, payment.getClientAmount(), DELTA);
    }

    @Test
    public void checkCoverReturnsTheApprovedCoverOrZero() {
        InsurancePayment payment = new InsurancePayment(policy, insurer, CARD);
        assertEquals(80.0, payment.checkCover(100, "OPERATION"), DELTA);
        insurer.approveCover = false;
        assertEquals(0.0, payment.checkCover(100, "OPERATION"), DELTA);
    }

    @Test
    public void claimedPlusClientEqualsTheAmountInEveryOutcome() {
        for (double amount : new double[] { 0.01, 19.99, 100, 2000.5 }) {
            InsurancePayment payment = new InsurancePayment(policy, insurer, CARD);
            assertTrue(payment.processPayment(amount, "MEDICINE"));
            assertEquals(amount, payment.getClaimedAmount() + payment.getClientAmount(), 0.006);
        }
    }

    @Test
    public void theProcessorKeepsItsPolicy() {
        assertEquals(policy, new InsurancePayment(policy, insurer, CARD).getPolicy());
    }
}
