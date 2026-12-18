package lhm.insurance;

import static lhm.TestSupport.DELTA;
import static lhm.TestSupport.assertViolates;
import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertSame;
import static org.junit.Assert.assertTrue;

import org.junit.Before;
import org.junit.Test;

import lhm.common.TreatmentType;

/** Unit tests of InsurancePolicy. Rules derived from the OCL of section 2.2; INV-10, INV-11, PRE-14, POST-16. */
public class InsurancePolicyTest {

    private Insurer insurer;

    @Before
    public void setUp() {
        insurer = new Insurer("INS-9", "Test Insurer");
    }

    private InsurancePolicy policy(double coverage, double treatmentSurcharge, double medicineSurcharge) {
        return new InsurancePolicy("POL-1", "PT-1", insurer, coverage, treatmentSurcharge, medicineSurcharge);
    }

    @Test
    public void fullCoverWithoutSurchargeCoversTheWholeAmount() {
        assertEquals(200.0, policy(100, 0, 0).calculateCover(200.0, "OPERATION"), DELTA);
    }

    @Test
    public void partialCoverAppliesTheCoveragePercent() {
        assertEquals(80.0, policy(80, 0, 0).calculateCover(100.0, "CONSULTATION"), DELTA);
    }

    @Test
    public void surchargeIsAddedBeforeTheCoveragePercent() {
        // 100 + 5% = 105, 80% of 105 = 84
        assertEquals(84.0, policy(80, 5, 10).calculateCover(100.0, "CONSULTATION"), DELTA);
    }

    @Test
    public void medicineHasItsOwnSurcharge() {
        // 20 + 10% = 22, 80% of 22 = 17.60
        assertEquals(17.6, policy(80, 5, 10).calculateCover(20.0, "MEDICINE"), DELTA);
        assertEquals(5.0, policy(80, 5, 10).applySurcharge("VACCINATION"), DELTA);
        assertEquals(10.0, policy(80, 5, 10).applySurcharge("MEDICINE"), DELTA);
    }

    @Test
    public void theCoverNeverGoesAboveTheAmount() {
        assertEquals(100.0, policy(100, 20, 20).calculateCover(100.0, "OPERATION"), DELTA);
    }

    @Test
    public void zeroCoverageCoversNothing() {
        assertEquals(0.0, policy(0, 0, 0).calculateCover(100.0, "OPERATION"), DELTA);
    }

    @Test
    public void theAmountMustBePositive() {
        assertViolates("PRE-14", () -> policy(80, 0, 0).calculateCover(0, "OPERATION"));
    }

    @Test
    public void coveragePercentMustBeBetweenZeroAndHundred() {
        assertViolates("INV-10", () -> policy(100.01, 0, 0));
        assertViolates("INV-10", () -> policy(-1, 0, 0));
        assertTrue(policy(0, 0, 0).violatedInvariants().isEmpty());
        assertTrue(policy(100, 0, 0).violatedInvariants().isEmpty());
    }

    @Test
    public void surchargesMustNotBeNegative() {
        assertViolates("INV-11", () -> policy(80, -1, 0));
        assertViolates("INV-11", () -> policy(80, 0, -1));
    }

    @Test
    public void aFaultyPolicyIsStoppedByPostCondition16() {
        InsurancePolicy faulty = new InsurancePolicy("POL-F", "PT-1", insurer, 80, 0, 0) {
            @Override
            public double applySurcharge(String category) {
                return -200;                                  // a defect: the cover would become negative
            }
        };
        assertViolates("POST-16", () -> faulty.calculateCover(100, "OPERATION"));
    }

    @Test
    public void theMedicineCategoryNameMatchesTheTreatmentType() {
        assertEquals(TreatmentType.MEDICINE.name(), InsurancePolicy.MEDICINE_CATEGORY);
    }

    @Test
    public void thePolicyIsRegisteredWithItsInsurer() {
        InsurancePolicy p = policy(80, 0, 0);
        assertTrue(insurer.hasIssued("POL-1"));
        assertSame(insurer, p.getInsurer());
        assertEquals("PT-1", p.getPatientId());
        assertTrue(insurer.violatedInvariants().isEmpty());
    }
}
