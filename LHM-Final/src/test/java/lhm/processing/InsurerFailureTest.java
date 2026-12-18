package lhm.processing;

import static lhm.TestSupport.DELTA;
import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import org.junit.Before;
import org.junit.Test;

import lhm.insurance.InsurancePolicy;
import lhm.insurance.Insurer;
import lhm.insurance.InsurerInterface;
import lhm.insurance.InsurerTimeoutException;

/**
 * Risk R1 of Assignment 1 (mitigation: timeouts and retries; contingency: the client pays in full with
 * PatientPayment). The insurer is replaced by one that times out a set number of times.
 */
public class InsurerFailureTest {

    private static final String CARD = "4111111111111111";

    /** An insurer whose calls time out the given number of times before they work. */
    private static class SlowInsurer implements InsurerInterface {
        int verifyTimeouts;
        int submitTimeouts;
        int cancelTimeouts;
        int verifyCalls;
        int submitCalls;
        int cancelCalls;
        double claimed;

        @Override
        public boolean verifyCover(String policyNo, double amount) {
            verifyCalls++;
            if (verifyCalls <= verifyTimeouts) {
                throw new InsurerTimeoutException("verifyCover");
            }
            return true;
        }

        @Override
        public boolean submitClaim(String policyNo, double amount) {
            submitCalls++;
            if (submitCalls <= submitTimeouts) {
                throw new InsurerTimeoutException("submitClaim");
            }
            claimed += amount;
            return true;
        }

        @Override
        public void cancelClaim(String policyNo, double amount) {
            cancelCalls++;
            if (cancelCalls <= cancelTimeouts) {
                throw new InsurerTimeoutException("cancelClaim");
            }
            claimed -= amount;
        }
    }

    private SlowInsurer insurer;
    private InsurancePolicy policy;

    @Before
    public void setUp() {
        insurer = new SlowInsurer();
        policy = new InsurancePolicy("POL-1", "PT-1", new Insurer("INS-9", "x"), 80, 0, 0);
    }

    @Test
    public void aCallThatTimesOutIsRetriedAndThenWorks() {
        insurer.verifyTimeouts = InsurancePayment.MAX_ATTEMPTS - 1;
        InsurancePayment payment = new InsurancePayment(policy, insurer, CARD);
        assertTrue(payment.processPayment(100, "CONSULTATION"));
        assertEquals(InsurancePayment.MAX_ATTEMPTS, insurer.verifyCalls);
        assertEquals(80.0, payment.getClaimedAmount(), DELTA);
        assertEquals(20.0, payment.getClientAmount(), DELTA);
    }

    @Test
    public void whenEveryTryTimesOutTheClientPaysInFullWithTheCard() {
        insurer.verifyTimeouts = 100;
        InsurancePayment payment = new InsurancePayment(policy, insurer, CARD);
        assertTrue(payment.processPayment(100, "CONSULTATION"));
        assertEquals(InsurancePayment.MAX_ATTEMPTS, insurer.verifyCalls);
        assertEquals(0.0, payment.getClaimedAmount(), DELTA);
        assertEquals(100.0, payment.getClientAmount(), DELTA);
        assertEquals(0, insurer.submitCalls);
    }

    @Test
    public void theTimedOutCoverIsNotApproved() {
        insurer.verifyTimeouts = 100;
        assertEquals(0.0, new InsurancePayment(policy, insurer, CARD).checkCover(100, "CONSULTATION"), DELTA);
    }

    @Test
    public void aClaimThatNeverGetsThroughMeansTheClientPaysInFull() {
        insurer.submitTimeouts = 100;
        InsurancePayment payment = new InsurancePayment(policy, insurer, CARD);
        assertTrue(payment.processPayment(100, "CONSULTATION"));
        assertEquals(InsurancePayment.MAX_ATTEMPTS, insurer.submitCalls);
        assertEquals(0.0, insurer.claimed, DELTA);
        assertEquals(100.0, payment.getClientAmount(), DELTA);
    }

    @Test
    public void aCancelThatTimesOutIsRetried() {
        insurer.cancelTimeouts = InsurancePayment.MAX_ATTEMPTS - 1;
        InsurancePayment payment = new InsurancePayment(policy, insurer, "4000000000000002");
        assertFalse(payment.processPayment(100, "CONSULTATION"));        // the card fails, so the claim is cancelled
        assertEquals(0.0, insurer.claimed, DELTA);
        assertEquals(0.0, payment.getUncancelledClaim(), DELTA);
    }

    @Test
    public void aCancelThatNeverGetsThroughIsRecordedForTheReconciliation() {
        insurer.cancelTimeouts = 100;
        InsurancePayment payment = new InsurancePayment(policy, insurer, "4000000000000002");
        assertFalse(payment.processPayment(100, "CONSULTATION"));
        assertEquals(InsurancePayment.MAX_ATTEMPTS, insurer.cancelCalls);
        assertEquals(80.0, insurer.claimed, DELTA);                      // the insurer still holds the claim
        assertEquals(80.0, payment.getUncancelledClaim(), DELTA);
        assertEquals(0.0, payment.getClaimedAmount(), DELTA);            // POST-18 still holds
    }
}
