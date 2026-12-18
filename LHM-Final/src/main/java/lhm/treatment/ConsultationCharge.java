package lhm.treatment;

import lhm.billing.Bill;
import lhm.common.TreatmentType;

/** Refined abstraction: the charge for consultations and check-ups. */
public class ConsultationCharge extends TreatmentCharge {

    public ConsultationCharge(String paymentId, TreatmentCourse course, Bill bill) {
        super(paymentId, course, bill);
    }

    @Override
    public String getCategory() {
        return TreatmentType.CONSULTATION.name();
    }

    @Override
    public double calculateAmount() {
        return totalOf(getCourse().getItems(TreatmentType.CONSULTATION));
    }
}
