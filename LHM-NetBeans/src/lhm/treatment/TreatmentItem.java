package lhm.treatment;

import java.util.ArrayList;
import java.util.List;

import lhm.common.TreatmentType;
import lhm.ocl.Constrained;
import lhm.ocl.Ocl;

/**
 * An item of a treatment course (abstract). Each subclass knows how to work out
 * the cost of its own type (calculateCost), so the course and the charge classes
 * can treat all items in the same way (polymorphism).
 */
public abstract class TreatmentItem implements Constrained {

    private final String itemId;
    private final String description;
    protected final double baseCost;
    private final TreatmentType category;
    private PaidStatus paymentStatus = PaidStatus.UNPAID;

    protected TreatmentItem(String itemId, String description, double baseCost, TreatmentType category) {
        this.itemId = itemId;
        this.description = description;
        this.baseCost = baseCost;
        this.category = category;
    }

    /** Cost of this item, worked out by the rule of its own treatment type. */
    public abstract double calculateCost();

    public String getItemId() {
        return itemId;
    }

    public String getDescription() {
        return description;
    }

    public double getBaseCost() {
        return baseCost;
    }

    public TreatmentType getCategory() {
        return category;
    }

    public PaidStatus getPaymentStatus() {
        return paymentStatus;
    }

    public boolean isPaid() {
        return paymentStatus == PaidStatus.PAID;
    }

    /** Called by TreatmentCourse.markPaid when the payment of the type is approved. */
    void markPaid() {
        paymentStatus = PaidStatus.PAID;
    }

    /** Invariants common to every item. */
    @Override
    public List<String> violatedInvariants() {
        List<String> violated = new ArrayList<String>();
        // context TreatmentItem inv INV-06: self.baseCost >= 0
        Ocl.check(violated, "INV-06", baseCost >= 0);
        return violated;
    }

    @Override
    public String toString() {
        return itemId + " " + description;
    }
}
