package lhm.treatment;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

import lhm.billing.Bill;
import lhm.common.Money;
import lhm.common.TreatmentType;
import lhm.ocl.Constrained;
import lhm.ocl.Ocl;

/**
 * A course of treatment for a patient. It owns its items (composition: an item
 * cannot exist without its course) and knows which of them are still unpaid.
 */
public class TreatmentCourse implements Constrained {

    private final int courseId;
    private final Patient patient;
    private final Practitioner practitioner;
    private final LocalDate startDate;
    private LocalDate endDate;
    private double estimatedCost;
    private boolean costAgreed;
    private double finalCost;
    private CourseStatus status = CourseStatus.ACTIVE;
    private PaidStatus paymentStatus = PaidStatus.UNPAID;
    private final List<TreatmentItem> items = new ArrayList<TreatmentItem>();
    private final List<Bill> bills = new ArrayList<Bill>();

    /** A course always starts with at least one item (multiplicity 1..*, INV-01). */
    public TreatmentCourse(int courseId, Patient patient, Practitioner practitioner, LocalDate startDate,
            TreatmentItem firstItem) {
        this.courseId = courseId;
        this.patient = patient;
        this.practitioner = practitioner;
        this.startDate = startDate;
        if (firstItem != null) {
            this.items.add(firstItem);
        }
        Ocl.assertInvariants(this);
        patient.addCourse(this);
    }

    // ---- operations of the class diagram ---------------------------------------

    /** The practitioner's estimate: the sum of the costs of all items. */
    public double estimateCost() {
        estimatedCost = Money.round2(Ocl.sum(items, TreatmentItem::calculateCost));
        return estimatedCost;
    }

    /**
     * Items of the given treatment type that are still unpaid
     * (getItems(treatmentType), messages 8 and 9 of Figure 3).
     */
    public List<TreatmentItem> getItems(TreatmentType type) {
        List<TreatmentItem> result = new ArrayList<TreatmentItem>();
        for (TreatmentItem item : items) {
            if (item.getCategory() == type && !item.isPaid()) {
                result.add(item);
            }
        }
        return result;
    }

    /** hasUnpaidItems(treatmentType), messages 3 and 4 of Figure 3. */
    public boolean hasUnpaidItems(TreatmentType type) {
        return !getItems(type).isEmpty();
    }

    /**
     * context TreatmentCourse::markPaid(type)  (message 35)
     * pre  PRE-12:  self.items->exists(i | i.category = type)
     * post POST-14: not self.hasUnpaidItems(type)
     */
    public void markPaid(TreatmentType type) {
        Ocl.pre("PRE-12", () -> Ocl.exists(items, i -> i.getCategory() == type));
        for (TreatmentItem item : items) {
            if (item.getCategory() == type) {
                item.markPaid();
            }
        }
        updatePaymentStatus();
        Ocl.post("POST-14", () -> !hasUnpaidItems(type));
    }

    /**
     * context TreatmentCourse::addItem(item: TreatmentItem)
     * pre  PRE-11:  item <> null and not self.items->includes(item)
     * post POST-13: self.items->size() = self.items@pre->size() + 1
     */
    public void addItem(TreatmentItem item) {
        Ocl.pre("PRE-11", () -> item != null && !items.contains(item));
        final int sizeBefore = items.size();
        items.add(item);
        updatePaymentStatus();
        Ocl.post("POST-13", () -> items.size() == sizeBefore + 1);
    }

    // ---- extra operations needed by the implementation -----------------------------

    /**
     * The client agrees the estimate at the start of the treatment (case study).
     * pre  PRE-18:  self.estimatedCost > 0
     * post POST-21: self.costAgreed = true
     */
    public void agreeCost() {
        Ocl.pre("PRE-18", () -> estimatedCost > 0);
        costAgreed = true;
        Ocl.post("POST-21", () -> costAgreed);
    }

    /** The final cost and the completion date are recorded at the end of the treatment (case study). */
    public void complete(LocalDate completionDate) {
        this.endDate = completionDate;
        this.finalCost = Money.round2(Ocl.sum(items, TreatmentItem::calculateCost));
        this.status = CourseStatus.COMPLETED;
        Ocl.assertInvariants(this);
    }

    /** The bill of one treatment type of this course (null when none has been opened yet). */
    public Bill findBill(TreatmentType type) {
        for (Bill bill : bills) {
            if (bill.getTreatmentType() == type) {
                return bill;
            }
        }
        return null;
    }

    /** The bill of one treatment type; it is created when the first invoice of the type is requested. */
    public Bill billFor(TreatmentType type) {
        Bill bill = findBill(type);
        if (bill == null) {
            bill = new Bill("B" + courseId + "-" + type, type);
            bills.add(bill);
        }
        return bill;
    }

    private void updatePaymentStatus() {
        boolean anyPaid = Ocl.exists(items, TreatmentItem::isPaid);
        boolean allPaid = Ocl.forAll(items, TreatmentItem::isPaid);
        paymentStatus = allPaid ? PaidStatus.PAID : (anyPaid ? PaidStatus.PARTLY_PAID : PaidStatus.UNPAID);
    }

    // ---- getters ------------------------------------------------------------------

    public int getCourseId() {
        return courseId;
    }

    public Patient getPatient() {
        return patient;
    }

    public Practitioner getPractitioner() {
        return practitioner;
    }

    public LocalDate getStartDate() {
        return startDate;
    }

    public LocalDate getEndDate() {
        return endDate;
    }

    public double getEstimatedCost() {
        return estimatedCost;
    }

    public boolean isCostAgreed() {
        return costAgreed;
    }

    public double getFinalCost() {
        return finalCost;
    }

    public CourseStatus getStatus() {
        return status;
    }

    public PaidStatus getPaymentStatus() {
        return paymentStatus;
    }

    /** All items of the course, paid or not. */
    public List<TreatmentItem> getAllItems() {
        return Collections.unmodifiableList(items);
    }

    public List<Bill> getBills() {
        return Collections.unmodifiableList(bills);
    }

    @Override
    public List<String> violatedInvariants() {
        List<String> violated = new ArrayList<String>();
        // context TreatmentCourse inv INV-01: self.items->size() >= 1
        Ocl.check(violated, "INV-01", items.size() >= 1);
        // context TreatmentCourse inv INV-02: self.patient->notEmpty() and self.practitioner->notEmpty()
        Ocl.check(violated, "INV-02", Ocl.notEmpty(patient) && Ocl.notEmpty(practitioner));
        // context TreatmentCourse inv INV-03: self.costAgreed implies self.estimatedCost > 0
        Ocl.check(violated, "INV-03", Ocl.implies(costAgreed, estimatedCost > 0));
        // context TreatmentCourse inv INV-04: self.bills->isUnique(treatmentType)
        Ocl.check(violated, "INV-04", Ocl.isUnique(bills, Bill::getTreatmentType));
        // context TreatmentCourse inv INV-05: self.endDate->notEmpty() implies self.endDate >= self.startDate
        Ocl.check(violated, "INV-05", Ocl.implies(endDate != null, endDate == null || !endDate.isBefore(startDate)));
        return violated;
    }
}
