package lhm.treatment;

import lhm.billing.Bill;
import lhm.common.TreatmentType;

/** Refined abstraction: the charge for operations (surgery). */
public class SurgeryCharge extends TreatmentCharge {

    public SurgeryCharge(String paymentId, TreatmentCourse course, Bill bill) {
        super(paymentId, course, bill);
    }

    @Override
    public String getCategory() {
        return TreatmentType.OPERATION.name();
    }

    @Override
    public double calculateAmount() {
        return totalOf(getCourse().getItems(TreatmentType.OPERATION));
    }
}
