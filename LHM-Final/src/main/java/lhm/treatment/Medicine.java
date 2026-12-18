package lhm.treatment;

import java.util.List;

import lhm.common.Money;
import lhm.common.TreatmentType;
import lhm.ocl.Ocl;

/** Medicine or tablets: cost = unit price (baseCost) x quantity. */
public class Medicine extends TreatmentItem {

    private final int quantity;

    public Medicine(String itemId, String description, double unitPrice, int quantity) {
        super(itemId, description, unitPrice, TreatmentType.MEDICINE);
        this.quantity = quantity;
        Ocl.assertInvariants(this);
    }

    public int getQuantity() {
        return quantity;
    }

    @Override
    public double calculateCost() {
        return Money.round2(baseCost * quantity);
    }

    @Override
    public List<String> violatedInvariants() {
        List<String> violated = super.violatedInvariants();
        // context Medicine inv INV-19: self.quantity >= 1
        Ocl.check(violated, "INV-19", quantity >= 1);
        return violated;
    }
}
