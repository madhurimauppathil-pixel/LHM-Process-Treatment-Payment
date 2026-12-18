package lhm.payment;

import static lhm.TestSupport.DELTA;
import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

import org.junit.Test;

import lhm.app.SeedData;
import lhm.billing.Bill;
import lhm.common.TreatmentType;
import lhm.processing.PatientPayment;
import lhm.processing.PaymentProcessor;
import lhm.treatment.PaymentStatus;
import lhm.treatment.TreatmentCharge;
import lhm.treatment.TreatmentCourse;

/**
 * Open/closed principle (Task 2.5 and 4.5 of Assignment 1): both sides of the Bridge can grow by adding
 * a class, without changing any existing class. The new classes (CashPayment, RepeatPrescriptionCharge)
 * are defined inside this test.
 */
public class BridgeExtensibilityTest {

    /** A new payment mechanism (implementor): cash at the reception desk. */
    static class CashPayment implements PaymentProcessor {
        double received;

        @Override
        public boolean processPayment(double amount, String category) {
            received += amount;
            return true;
        }
    }

    /** A new refined abstraction: the charge for a repeat prescription (the case study mentions repeat prescriptions). */
    static class RepeatPrescriptionCharge extends TreatmentCharge {
        RepeatPrescriptionCharge(String id, TreatmentCourse course, Bill bill) {
            super(id, course, bill);
        }

        @Override
        public String getCategory() {
            return TreatmentType.MEDICINE.name();
        }

        @Override
        public double calculateAmount() {
            return totalOf(getCourse().getItems(TreatmentType.MEDICINE));
        }
    }

    @Test
    public void aNewPaymentMechanismWorksWithEveryExistingCharge() {
        SeedData data = new SeedData();
        Bill bill = data.course1002.billFor(TreatmentType.CONSULTATION);
        TreatmentCharge charge = new lhm.treatment.ConsultationCharge("PX", data.course1002, bill);
        charge.calculateAmount();
        CashPayment cash = new CashPayment();
        charge.setProcessor(cash);
        assertTrue(charge.pay());
        assertEquals(100.0, cash.received, DELTA);
        assertEquals(PaymentStatus.APPROVED, charge.getStatus());
    }

    @Test
    public void aNewTreatmentChargeWorksWithAnExistingMechanism() {
        SeedData data = new SeedData();
        Bill bill = data.course1002.billFor(TreatmentType.MEDICINE);
        TreatmentCharge charge = new RepeatPrescriptionCharge("PY", data.course1002, bill);
        assertEquals(20.0, charge.calculateAmount(), DELTA);
        charge.setProcessor(new PatientPayment(SeedData.VALID_CARD));
        assertTrue(charge.pay());
        assertEquals(0.0, bill.getOutstandingBalance(), DELTA);
    }
}
