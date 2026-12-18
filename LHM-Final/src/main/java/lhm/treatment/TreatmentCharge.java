package lhm.treatment;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

import lhm.billing.Bill;
import lhm.common.Money;
import lhm.common.TreatmentType;
import lhm.ocl.Constrained;
import lhm.ocl.Ocl;
import lhm.processing.PaymentProcessor;

/**
 * The Abstraction of the Bridge (Task 4): what is paid for. A charge is the payment of the unpaid
 * items of one treatment type of a course. It does not know HOW the money is collected: it holds a
 * PaymentProcessor (the bridge) that can be changed at run time (for example after a declined payment).
 */
public abstract class TreatmentCharge implements Constrained {

    private final String paymentId;
    private final TreatmentCourse course;
    private final Bill bill;
    private double amount;
    private PaymentStatus status = PaymentStatus.PENDING;
    private LocalDate date;
    protected PaymentProcessor processor;

    protected TreatmentCharge(String paymentId, TreatmentCourse course, Bill bill) {
        this.paymentId = paymentId;
        this.course = course;
        this.bill = bill;
        Ocl.assertInvariants(this);
    }

    /** The treatment type of this charge, as text (for example "MEDICINE"). */
    public abstract String getCategory();

    /**
     * Works out the amount of the unpaid items of this charge's own type (messages 7 to 14).
     * Each subclass chooses the items of its own type and calls totalOf.
     */
    public abstract double calculateAmount();

    /**
     * Totals the costs of the items and sets the total as the amount due of the bill.
     * context TreatmentCharge::calculateAmount(): Real
     * post POST-09: result = self.course.getItems(category)->collect(calculateCost())->sum()
     *               and self.course.getItems(category)->forAll(i | i.category.name = self.category)
     */
    protected double totalOf(List<TreatmentItem> items) {
        double result = Money.round2(Ocl.sum(items, TreatmentItem::calculateCost));           // loop, message 10
        amount = result;
        bill.calculateAmountDue(result);                                                     // 11, 12
        Ocl.post("POST-09", () -> Money.same(result, Ocl.sum(course.getItems(TreatmentType.valueOf(getCategory())),
                TreatmentItem::calculateCost))
                && Ocl.forAll(items, i -> i.getCategory().name().equals(getCategory())));
        return result;
    }

    /**
     * Chooses the processor (the Bridge link) before paying (message 17).
     */
    public void setProcessor(PaymentProcessor processor) {
        this.processor = processor;
    }

    /**
     * Pays the amount with the processor (messages 18 to 33).
     * context TreatmentCharge::pay(): Boolean
     * pre  PRE-08:  self.processor->notEmpty() and (self.status = PENDING or self.status = DECLINED)
     * post POST-10: result = (self.status = APPROVED)
     */
    public boolean pay() {
        Ocl.pre("PRE-08", () -> processor != null
                && (status == PaymentStatus.PENDING || status == PaymentStatus.DECLINED));
        boolean approved = processor.processPayment(amount, getCategory());                  // 19 - 31
        if (approved) {
            status = PaymentStatus.APPROVED;
            date = LocalDate.now();
            bill.recordPayment(amount);                                                      // 32, 33
        } else {
            status = PaymentStatus.DECLINED;
        }
        Ocl.post("POST-10", () -> approved == (status == PaymentStatus.APPROVED));
        Ocl.assertInvariants(this);
        return approved;
    }

    /**
     * Cancels a payment that the client does not want to make (flow 3b, messages 48 to 51).
     * context TreatmentCharge::cancel()
     * pre  PRE-05:  self.status <> APPROVED
     * post POST-06: self.status = CANCELLED
     */
    public void cancel() {
        Ocl.pre("PRE-05", () -> status != PaymentStatus.APPROVED);
        status = PaymentStatus.CANCELLED;
        Ocl.post("POST-06", () -> status == PaymentStatus.CANCELLED);
    }

    /** The outstanding balance of the bill that this payment is recorded against (messages 38 to 43). */
    public double getOutstandingBalance() {
        return bill.getOutstandingBalance();
    }

    public PaymentStatus getStatus() {
        return status;
    }

    /** The receipt exists only when the payment is approved (step 5a); there is no Receipt class. */
    public String getReceipt() {
        if (status != PaymentStatus.APPROVED) {
            return null;
        }
        return String.format("RECEIPT %s | %s | course %d | %s | paid GBP %.2f | %s", paymentId, getCategory(),
                course.getCourseId(), course.getPatient().getName(), amount, date);
    }

    public String getPaymentId() {
        return paymentId;
    }

    public TreatmentCourse getCourse() {
        return course;
    }

    public Bill getBill() {
        return bill;
    }

    public double getAmount() {
        return amount;
    }

    public LocalDate getDate() {
        return date;
    }

    public PaymentProcessor getProcessor() {
        return processor;
    }

    @Override
    public List<String> violatedInvariants() {
        List<String> violated = new ArrayList<String>();
        // context TreatmentCharge inv INV-12: self.bill->notEmpty() and self.course->notEmpty() and self.amount >= 0
        Ocl.check(violated, "INV-12", Ocl.notEmpty(bill) && Ocl.notEmpty(course) && amount >= 0);
        // context TreatmentCharge inv INV-13: self.status = APPROVED implies self.date->notEmpty()
        Ocl.check(violated, "INV-13", Ocl.implies(status == PaymentStatus.APPROVED, date != null));
        return violated;
    }
}
