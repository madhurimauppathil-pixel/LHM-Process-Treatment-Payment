package lhm.treatment;

import lhm.billing.Bill;
import lhm.common.TreatmentType;

/** Refined abstraction: the charge for medicine and tablets. */
public class MedicineCharge extends TreatmentCharge {

    public MedicineCharge(String paymentId, TreatmentCourse course, Bill bill) {
        super(paymentId, course, bill);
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
