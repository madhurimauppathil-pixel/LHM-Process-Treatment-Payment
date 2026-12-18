package lhm.insurance;

import static lhm.TestSupport.DELTA;
import static lhm.TestSupport.assertViolates;
import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import org.junit.Before;
import org.junit.Test;

/** Unit tests of the simulated Insurer (InsurerInterface): PRE-16, PRE-17, POST-19, POST-20, INV-17. */
public class InsurerTest {

    private Insurer insurer;

    @Before
    public void setUp() {
        insurer = new Insurer("INS-9", "Test Insurer");
        new InsurancePolicy("POL-1", "PT-1", insurer, 80, 0, 0);
    }

    @Test
    public void verifyCoverApprovesAnActivePolicy() {
        assertTrue(insurer.verifyCover("POL-1", 100));
    }

    @Test
    public void verifyCoverRejectsUnknownAndSuspendedPolicies() {
        assertFalse(insurer.verifyCover("POL-404", 100));
        insurer.suspend("POL-1");
        assertFalse(insurer.isActive("POL-1"));
        assertFalse(insurer.verifyCover("POL-1", 100));
    }

    @Test
    public void verifyCoverRespectsTheClaimLimit() {
        assertTrue(insurer.verifyCover("POL-1", Insurer.CLAIM_LIMIT));
        assertFalse(insurer.verifyCover("POL-1", Insurer.CLAIM_LIMIT + 0.01));
        assertFalse(insurer.verifyCover("POL-1", 0));
    }

    @Test
    public void claimsAreAddedAndCancelled() {
        assertTrue(insurer.submitClaim("POL-1", 100));
        assertTrue(insurer.submitClaim("POL-1", 50));
        assertEquals(150.0, insurer.claimedTotal("POL-1"), DELTA);
        insurer.cancelClaim("POL-1", 100);
        assertEquals(50.0, insurer.claimedTotal("POL-1"), DELTA);
    }

    @Test
    public void aClaimAboveTheLimitIsNotAccepted() {
        assertFalse(insurer.submitClaim("POL-1", 6000));
        assertEquals(0.0, insurer.claimedTotal("POL-1"), DELTA);
    }

    @Test
    public void claimsNeedAnIssuedPolicyAndCannotBeCancelledTwice() {
        assertViolates("PRE-16", () -> insurer.submitClaim("POL-404", 10));
        insurer.submitClaim("POL-1", 40);
        assertViolates("PRE-17", () -> insurer.cancelClaim("POL-1", 41));
    }

    @Test
    public void theInsurerAndItsPoliciesAreConsistent() {
        assertTrue(insurer.violatedInvariants().isEmpty());
        assertEquals(1, insurer.getPolicies().size());
        assertEquals("INS-9", insurer.getInsurerId());
        assertEquals("Test Insurer", insurer.getName());
    }

    @Test
    public void aPolicyOfAnotherInsurerBreaksInvariant17() {
        Insurer other = new Insurer("INS-8", "Other");
        InsurancePolicy foreign = new InsurancePolicy("POL-2", "PT-2", other, 50, 0, 0);
        lhm.TestSupport.setField(insurer, "policies", new java.util.ArrayList<InsurancePolicy>(
                java.util.Arrays.asList(foreign)));
        assertTrue(insurer.violatedInvariants().contains("INV-17"));
    }
}
