package lhm.treatment;

import static lhm.TestSupport.DELTA;
import static lhm.TestSupport.assertViolates;
import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import java.util.Arrays;
import java.util.List;

import org.junit.Test;

import lhm.common.TreatmentType;
import lhm.ocl.Ocl;

/** Unit tests of the four treatment item classes (cost rules, INV-06, INV-07, INV-18, INV-19). */
public class TreatmentItemTest {

    @Test
    public void operationCostUsesComplexityAndDuration() {
        Operation op = new Operation("OP-1", "Knee arthroscopy", 800, 2, 2);
        assertEquals(2000.0, op.calculateCost(), DELTA);          // 800 x 2 + 2 x 200
        assertEquals(TreatmentType.OPERATION, op.getCategory());
    }

    @Test
    public void operationDurationCanChangeDuringTheTreatment() {
        Operation op = new Operation("OP-1", "Knee arthroscopy", 800, 2, 2);
        op.changeDuration(3);
        assertEquals(2200.0, op.calculateCost(), DELTA);          // 800 x 2 + 3 x 200
        assertViolates("INV-07", () -> op.changeDuration(0));
    }

    @Test
    public void vaccinationCostUsesDosesAndAdditionalFee() {
        assertEquals(150.0, new Vaccination("VA-1", "Hepatitis B", 45, 3, 15).calculateCost(), DELTA);
    }

    @Test
    public void consultationCostUsesAdditionalFee() {
        assertEquals(150.0, new Consultation("CO-1", "Pre-operative", 120, 30).calculateCost(), DELTA);
    }

    @Test
    public void medicineCostUsesUnitPriceAndQuantity() {
        assertEquals(21.0, new Medicine("ME-1", "Amoxicillin", 0.50, 42).calculateCost(), DELTA);
    }

    @Test
    public void costsAreRoundedToPennies() {
        assertEquals(1.0, new Medicine("ME-9", "Test", 0.333, 3).calculateCost(), DELTA);
    }

    @Test
    public void polymorphismGivesTheRightCostForEachItemType() {
        List<TreatmentItem> items = Arrays.asList(
                new Operation("OP-1", "o", 800, 2, 2), new Vaccination("VA-1", "v", 45, 3, 15),
                new Consultation("CO-1", "c", 120, 30), new Medicine("ME-1", "m", 0.5, 42));
        assertEquals(2000 + 150 + 150 + 21, Ocl.sum(items, TreatmentItem::calculateCost), DELTA);
    }

    @Test
    public void newItemsAreUnpaid() {
        TreatmentItem item = new Consultation("CO-1", "c", 120, 30);
        assertEquals(PaidStatus.UNPAID, item.getPaymentStatus());
        assertFalse(item.isPaid());
    }

    @Test
    public void invariantsRejectInvalidItems() {
        assertViolates("INV-06", () -> new Consultation("CO-1", "c", -1, 0));
        assertViolates("INV-07", () -> new Operation("OP-1", "o", 100, 0, 1));
        assertViolates("INV-07", () -> new Operation("OP-1", "o", 100, 6, 1));
        assertViolates("INV-07", () -> new Operation("OP-1", "o", 100, 3, 0));
        assertViolates("INV-18", () -> new Vaccination("VA-1", "v", 10, 0, 0));
        assertViolates("INV-18", () -> new Vaccination("VA-1", "v", 10, 1, -5));
        assertViolates("INV-19", () -> new Medicine("ME-1", "m", 1, 0));
    }

    @Test
    public void limitValuesOfTheInvariantsAreAccepted() {
        assertTrue(new Operation("OP-1", "o", 0, 1, 0.5).violatedInvariants().isEmpty());
        assertTrue(new Operation("OP-1", "o", 0, 5, 0.5).violatedInvariants().isEmpty());
        assertTrue(new Medicine("ME-1", "m", 0, 1).violatedInvariants().isEmpty());
    }

    @Test
    public void treatmentTypeParsing() {
        assertEquals(TreatmentType.MEDICINE, TreatmentType.parse("medicine"));
        assertEquals(TreatmentType.OPERATION, TreatmentType.parse(" OPERATION "));
        try {
            TreatmentType.parse("surgery");
        } catch (IllegalArgumentException e) {
            return;
        }
        org.junit.Assert.fail("unknown type must be rejected");
    }
}
