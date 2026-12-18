package lhm.treatment;

import lhm.common.Money;
import lhm.common.TreatmentType;

/** A consultation or check-up: cost = baseCost + additionalFee (the variable additional fee of the case study). */
public class Consultation extends TreatmentItem {

    private final double additionalFee;

    public Consultation(String itemId, String description, double baseCost, double additionalFee) {
        super(itemId, description, baseCost, TreatmentType.CONSULTATION);
        this.additionalFee = additionalFee;
        lhm.ocl.Ocl.assertInvariants(this);
    }

    public double getAdditionalFee() {
        return additionalFee;
    }

    @Override
    public double calculateCost() {
        return Money.round2(baseCost + additionalFee);
    }
}
