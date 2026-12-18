package lhm.payment;

import static lhm.TestSupport.DELTA;
import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collection;
import java.util.List;

import org.junit.Test;
import org.junit.runner.RunWith;
import org.junit.runners.Parameterized.Parameters;
import org.junit.runners.Parameterized;

import lhm.app.SeedData;
import lhm.billing.Bill;
import lhm.common.TreatmentType;
import lhm.processing.InsurancePayment;
import lhm.processing.PatientPayment;
import lhm.treatment.ConsultationCharge;
import lhm.treatment.MedicineCharge;
import lhm.treatment.PaymentStatus;
import lhm.treatment.SurgeryCharge;
import lhm.treatment.TreatmentCharge;
import lhm.treatment.VaccinationCharge;

/**
 * The 4 x 2 = 8 combinations of the Bridge (Task 4 of Assignment 1): every treatment type paid by
 * the client alone and through the insurance policy. Only 4 + 2 = 6 classes are needed.
 */
@RunWith(Parameterized.class)
public class BridgeCombinationsTest {

    @Parameters(name = "{1} paid by {3}")
    public static Collection<Object[]> combinations() {
        List<Object[]> list = new ArrayList<Object[]>();
        Object[][] types = {
                { 1001, TreatmentType.OPERATION, "POL-1001", SurgeryCharge.class, 2000.0 },
                { 1002, TreatmentType.VACCINATION, "POL-2002", VaccinationCharge.class, 180.0 },
                { 1002, TreatmentType.CONSULTATION, "POL-2002", ConsultationCharge.class, 100.0 },
                { 1002, TreatmentType.MEDICINE, "POL-2002", MedicineCharge.class, 20.0 } };
        for (Object[] t : types) {
            list.add(new Object[] { t[0], t[1], t[2], "CLIENT", t[3], t[4] });
            list.add(new Object[] { t[0], t[1], t[2], "INSURER", t[3], t[4] });
        }
        return list;
    }

    private final int courseId;
    private final TreatmentType type;
    private final String policyNo;
    private final String mechanism;
    private final Class<?> chargeClass;
    private final double amount;

    public BridgeCombinationsTest(int courseId, TreatmentType type, String policyNo, String mechanism,
            Class<?> chargeClass, double amount) {
        this.courseId = courseId;
        this.type = type;
        this.policyNo = policyNo;
        this.mechanism = mechanism;
        this.chargeClass = chargeClass;
        this.amount = amount;
    }

    @Test
    public void everyCombinationIsApproved() {
        SeedData data = new SeedData();
        Bill bill = data.system.getInvoice(PaymentSystem.invoiceId(courseId, type));
        PaymentDetails details = mechanism.equals("CLIENT") ? PaymentDetails.client(SeedData.VALID_CARD)
                : PaymentDetails.insurer(policyNo, SeedData.VALID_CARD);
        TreatmentCharge payment = data.system.processTreatmentPayment(new PaymentRequest(bill.getPaymentId(), details));

        assertEquals(PaymentStatus.APPROVED, payment.getStatus());
        assertEquals(chargeClass, payment.getClass());                                  // abstraction side
        assertEquals(mechanism.equals("CLIENT") ? PatientPayment.class : InsurancePayment.class,
                payment.getProcessor().getClass());                                    // implementor side
        assertEquals(amount, payment.getAmount(), DELTA);
        assertEquals(0.0, bill.getOutstandingBalance(), DELTA);
        assertTrue(data.system.violatedInvariants().isEmpty());
        if (mechanism.equals("INSURER")) {
            InsurancePayment insurance = (InsurancePayment) payment.getProcessor();
            assertEquals(amount, insurance.getClaimedAmount() + insurance.getClientAmount(), 0.006);
            assertTrue(insurance.getClaimedAmount() > 0);
        }
        assertEquals(Arrays.asList(amount), bill.getPayments());
    }
}
