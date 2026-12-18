package lhm.billing;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

import lhm.common.Money;
import lhm.common.TreatmentType;
import lhm.ocl.Constrained;
import lhm.ocl.Ocl;

/**
 * The bill of one treatment type of a course (Invoice in the system interface).
 * It records the amount due, the outstanding balance and all payments received.
 */
public class Bill implements Constrained {

    private final String billId;
    private final TreatmentType treatmentType;
    private double amountDue;
    private double outstandingBalance;
    private final List<Double> payments = new ArrayList<Double>();
    private String paymentId;

    public Bill(String billId, TreatmentType treatmentType) {
        this.billId = billId;
        this.treatmentType = treatmentType;
    }

    /**
     * Sets the total worked out by TreatmentCharge.calculateAmount as the amount due
     * (messages 11 and 12 of Figure 3). Payments received earlier stay in the bill.
     * context Bill::calculateAmountDue(total: Real)
     * pre  PRE-09:  total > 0
     * post POST-11: self.outstandingBalance = total and self.amountDue = self.payments->sum() + total
     */
    public void calculateAmountDue(double total) {
        Ocl.pre("PRE-09", () -> total > 0);
        double paidSoFar = Ocl.sum(payments, Double::doubleValue);
        amountDue = Money.round2(paidSoFar + total);
        outstandingBalance = Money.round2(total);
        Ocl.post("POST-11", () -> Money.same(outstandingBalance, total)
                && Money.same(amountDue, Ocl.sum(payments, Double::doubleValue) + total));
        Ocl.assertInvariants(this);
    }

    /**
     * Records an approved payment against the bill (message 32).
     * context Bill::recordPayment(amount: Real)
     * pre  PRE-10:  amount > 0 and amount <= self.outstandingBalance
     * post POST-12: self.outstandingBalance = self.outstandingBalance@pre - amount
     *               and self.payments->size() = self.payments@pre->size() + 1
     */
    public void recordPayment(double amount) {
        Ocl.pre("PRE-10", () -> amount > 0 && amount <= outstandingBalance + 0.005);
        final double balanceBefore = outstandingBalance;
        final int paymentsBefore = payments.size();
        payments.add(amount);
        outstandingBalance = Money.round2(balanceBefore - amount);
        if (outstandingBalance < 0) {
            outstandingBalance = 0;
        }
        Ocl.post("POST-12", () -> Money.same(outstandingBalance, balanceBefore - amount)
                && payments.size() == paymentsBefore + 1);
        Ocl.assertInvariants(this);
    }

    /** True when nothing is left to pay. */
    public boolean isSettled() {
        return outstandingBalance <= 0.005;
    }

    /** The invoice must carry the id of the payment that was opened for it (section 2.3 of Assignment 1). */
    public void setPaymentId(String paymentId) {
        this.paymentId = paymentId;
    }

    public String getBillId() {
        return billId;
    }

    public TreatmentType getTreatmentType() {
        return treatmentType;
    }

    public double getAmountDue() {
        return amountDue;
    }

    public double getOutstandingBalance() {
        return outstandingBalance;
    }

    public String getPaymentId() {
        return paymentId;
    }

    public List<Double> getPayments() {
        return Collections.unmodifiableList(payments);
    }

    @Override
    public List<String> violatedInvariants() {
        List<String> violated = new ArrayList<String>();
        // context Bill inv INV-08: self.outstandingBalance = self.amountDue - self.payments->sum()
        Ocl.check(violated, "INV-08",
                Money.same(outstandingBalance, amountDue - Ocl.sum(payments, Double::doubleValue)));
        // context Bill inv INV-09: self.outstandingBalance >= 0
        Ocl.check(violated, "INV-09", outstandingBalance >= 0);
        return violated;
    }
}
