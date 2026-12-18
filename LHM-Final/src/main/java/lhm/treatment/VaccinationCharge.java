package lhm.treatment;

import lhm.billing.Bill;
import lhm.common.TreatmentType;

/** Refined abstraction: the charge for vaccinations. */
public class VaccinationCharge extends TreatmentCharge {

    public VaccinationCharge(String paymentId, TreatmentCourse course, Bill bill) {
        super(paymentId, course, bill);
    }

    @Override
    public String getCategory() {
        return TreatmentType.VACCINATION.name();
    }

    @Override
    public double calculateAmount() {
        return totalOf(getCourse().getItems(TreatmentType.VACCINATION));
    }
}
