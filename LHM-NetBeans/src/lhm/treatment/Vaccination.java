package lhm.treatment;

import java.util.List;

import lhm.common.Money;
import lhm.common.TreatmentType;
import lhm.ocl.Ocl;

/** A vaccination: cost = baseCost x doses + additionalFee (the variable additional fee of the case study). */
public class Vaccination extends TreatmentItem {

    private final int doses;
    private final double additionalFee;

    public Vaccination(String itemId, String description, double baseCost, int doses, double additionalFee) {
        super(itemId, description, baseCost, TreatmentType.VACCINATION);
        this.doses = doses;
        this.additionalFee = additionalFee;
        Ocl.assertInvariants(this);
    }

    public int getDoses() {
        return doses;
    }

    public double getAdditionalFee() {
        return additionalFee;
    }

    @Override
    public double calculateCost() {
        return Money.round2(baseCost * doses + additionalFee);
    }

    @Override
    public List<String> violatedInvariants() {
        List<String> violated = super.violatedInvariants();
        // context Vaccination inv INV-18: self.doses >= 1 and self.additionalFee >= 0
        Ocl.check(violated, "INV-18", doses >= 1 && additionalFee >= 0);
        return violated;
    }
}
