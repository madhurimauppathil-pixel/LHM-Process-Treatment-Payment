package lhm.treatment;

import java.util.List;

import lhm.common.Money;
import lhm.common.TreatmentType;
import lhm.ocl.Ocl;

/**
 * An operation (surgery). Charged according to its complexity and duration,
 * which may change during the treatment (case study).
 * cost = baseCost x complexity + durationHours x THEATRE_RATE
 */
public class Operation extends TreatmentItem {

    public static final double THEATRE_RATE = 200.0;

    private int complexity;
    private double durationHours;

    public Operation(String itemId, String description, double baseCost, int complexity, double durationHours) {
        super(itemId, description, baseCost, TreatmentType.OPERATION);
        this.complexity = complexity;
        this.durationHours = durationHours;
        Ocl.assertInvariants(this);
    }

    /** The duration may be changed during the treatment (case study). */
    public void changeDuration(double newDurationHours) {
        this.durationHours = newDurationHours;
        Ocl.assertInvariants(this);
    }

    public int getComplexity() {
        return complexity;
    }

    public double getDurationHours() {
        return durationHours;
    }

    @Override
    public double calculateCost() {
        return Money.round2(baseCost * complexity + durationHours * THEATRE_RATE);
    }

    @Override
    public List<String> violatedInvariants() {
        List<String> violated = super.violatedInvariants();
        // context Operation inv INV-07: self.complexity >= 1 and self.complexity <= 5 and self.durationHours > 0
        Ocl.check(violated, "INV-07", complexity >= 1 && complexity <= 5 && durationHours > 0);
        return violated;
    }
}
