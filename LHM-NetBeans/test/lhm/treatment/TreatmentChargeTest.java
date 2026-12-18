package lhm.treatment;

import static lhm.TestSupport.DELTA;
import static lhm.TestSupport.assertViolates;
import static lhm.TestSupport.setField;
import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

import org.junit.Before;
import org.junit.Test;

import lhm.app.SeedData;
import lhm.billing.Bill;
import lhm.common.TreatmentType;
import lhm.processing.PatientPayment;
import lhm.processing.PaymentProcessor;

/** Unit tests of the four charge classes (the abstraction side of the Bridge): POST-09, PRE-05, PRE-08, POST-10. */
public class TreatmentChargeTest {

    private static final PaymentProcessor ALWAYS = (amount, category) -> true;
    private static final PaymentProcessor NEVER = (amount, category) -> false;

    private SeedData data;

    @Before
    public void setUp() {
        data = new SeedData();
    }

    private Bill bill(TreatmentCourse course, TreatmentType type) {
        return course.billFor(type);
    }

    @Test
    public void everyChargeClassWorksOutTheAmountOfItsOwnType() {
        assertEquals(2000.0, new SurgeryCharge("P1", data.course1001, bill(data.course1001, TreatmentType.OPERATION))
                .calculateAmount(), DELTA);
        assertEquals(180.0, new VaccinationCharge("P2", data.course1002, bill(data.course1002, TreatmentType.VACCINATION))
                .calculateAmount(), DELTA);
        assertEquals(150.0, new ConsultationCharge("P3", data.course1001, bill(data.course1001, TreatmentType.CONSULTATION))
                .calculateAmount(), DELTA);
        assertEquals(30.0, new MedicineCharge("P4", data.course1001, bill(data.course1001, TreatmentType.MEDICINE))
                .calculateAmount(), DELTA);
    }

    @Test
    public void everyChargeClassReportsItsCategory() {
        assertEquals("OPERATION", new SurgeryCharge("P1", data.course1001, bill(data.course1001, TreatmentType.OPERATION)).getCategory());
        assertEquals("VACCINATION", new VaccinationCharge("P2", data.course1002, bill(data.course1002, TreatmentType.VACCINATION)).getCategory());
        assertEquals("CONSULTATION", new ConsultationCharge("P3", data.course1001, bill(data.course1001, TreatmentType.CONSULTATION)).getCategory());
        assertEquals("MEDICINE", new MedicineCharge("P4", data.course1001, bill(data.course1001, TreatmentType.MEDICINE)).getCategory());
    }

    @Test
    public void calculateAmountSetsTheAmountDueOnTheBill() {
        Bill bill = bill(data.course1001, TreatmentType.MEDICINE);
        TreatmentCharge charge = new MedicineCharge("P1", data.course1001, bill);
        charge.calculateAmount();
        assertEquals(30.0, bill.getAmountDue(), DELTA);
        assertEquals(30.0, charge.getOutstandingBalance(), DELTA);
        assertEquals(PaymentStatus.PENDING, charge.getStatus());
    }

    private TreatmentCharge pendingMedicineCharge() {
        TreatmentCharge charge = new MedicineCharge("P1", data.course1001, bill(data.course1001, TreatmentType.MEDICINE));
        charge.calculateAmount();
        return charge;
    }

    @Test
    public void payingWithoutAProcessorViolatesPre08() {
        assertViolates("PRE-08", pendingMedicineCharge()::pay);
    }

    @Test
    public void approvedPaymentIsRecordedOnTheBillWithADateAndAReceipt() {
        TreatmentCharge charge = pendingMedicineCharge();
        charge.setProcessor(ALWAYS);
        assertTrue(charge.pay());
        assertEquals(PaymentStatus.APPROVED, charge.getStatus());
        assertNotNull(charge.getDate());
        assertEquals(0.0, charge.getOutstandingBalance(), DELTA);
        assertTrue(charge.getReceipt().contains("P1"));
        assertTrue(charge.getReceipt().contains("30.00"));
        assertTrue(charge.violatedInvariants().isEmpty());
    }

    @Test
    public void declinedPaymentLeavesTheBillUnchangedAndGivesNoReceipt() {
        TreatmentCharge charge = pendingMedicineCharge();
        charge.setProcessor(NEVER);
        assertFalse(charge.pay());
        assertEquals(PaymentStatus.DECLINED, charge.getStatus());
        assertEquals(30.0, charge.getOutstandingBalance(), DELTA);
        assertNull(charge.getReceipt());
        assertNull(charge.getDate());
    }

    @Test
    public void theProcessorCanBeChangedAtRunTimeAfterADeclinedPayment() {
        TreatmentCharge charge = pendingMedicineCharge();
        charge.setProcessor(NEVER);
        assertFalse(charge.pay());
        charge.setProcessor(new PatientPayment(SeedData.VALID_CARD));          // the other side of the Bridge changes
        assertTrue(charge.pay());
        assertEquals(PaymentStatus.APPROVED, charge.getStatus());
    }

    @Test
    public void anApprovedPaymentCannotBePaidOrCancelledAgain() {
        TreatmentCharge charge = pendingMedicineCharge();
        charge.setProcessor(ALWAYS);
        charge.pay();
        assertViolates("PRE-08", charge::pay);
        assertViolates("PRE-05", charge::cancel);
    }

    @Test
    public void aPendingOrDeclinedPaymentCanBeCancelled() {
        TreatmentCharge pending = pendingMedicineCharge();
        pending.cancel();
        assertEquals(PaymentStatus.CANCELLED, pending.getStatus());
        assertViolates("PRE-08", () -> {
            pending.setProcessor(ALWAYS);
            pending.pay();
        });
        TreatmentCharge declined = pendingMedicineCharge();
        declined.setProcessor(NEVER);
        declined.pay();
        declined.cancel();
        assertEquals(PaymentStatus.CANCELLED, declined.getStatus());
    }

    @Test
    public void aChargeThatMixesTreatmentTypesViolatesPost09() {
        TreatmentCharge faulty = new TreatmentCharge("PX", data.course1001, bill(data.course1001, TreatmentType.MEDICINE)) {
            @Override
            public String getCategory() {
                return "MEDICINE";
            }

            @Override
            public double calculateAmount() {
                return totalOf(getCourse().getItems(TreatmentType.OPERATION));      // a defect: wrong items
            }
        };
        assertViolates("POST-09", faulty::calculateAmount);
    }

    @Test
    public void invariantsFindACorruptedCharge() {
        TreatmentCharge charge = pendingMedicineCharge();
        setField(charge, "status", PaymentStatus.APPROVED);                       // approved without a date
        assertTrue(charge.violatedInvariants().contains("INV-13"));
        setField(charge, "amount", -5.0);
        assertTrue(charge.violatedInvariants().contains("INV-12"));
    }

    @Test
    public void aChargeNeedsABillAndACourse() {
        assertViolates("INV-12", () -> new MedicineCharge("P1", data.course1001, null));
        assertViolates("INV-12", () -> new MedicineCharge("P1", null, bill(data.course1001, TreatmentType.MEDICINE)));
    }
}
