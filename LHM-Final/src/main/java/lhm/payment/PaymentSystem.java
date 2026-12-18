package lhm.payment;

import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import lhm.billing.Bill;
import lhm.common.Money;
import lhm.common.TreatmentType;
import lhm.insurance.InsurancePolicy;
import lhm.insurance.Insurer;
import lhm.ocl.Constrained;
import lhm.ocl.Ocl;
import lhm.processing.InsurancePayment;
import lhm.processing.PatientPayment;
import lhm.processing.PaymentProcessor;
import lhm.treatment.ConsultationCharge;
import lhm.treatment.MedicineCharge;
import lhm.treatment.PaymentStatus;
import lhm.treatment.SurgeryCharge;
import lhm.treatment.TreatmentCharge;
import lhm.treatment.TreatmentCourse;
import lhm.treatment.TreatmentItem;
import lhm.treatment.VaccinationCharge;

/**
 * The system class: it realises PaymentSystemInterface, finds the objects and runs the steps in order.
 * It is the "client" of the Bridge: it chooses the processor with selectProcessor and gives it to the charge.
 * The comments above each operation give the OCL of Task 2 and the message numbers of Figure 3.
 */
public class PaymentSystem implements PaymentSystemInterface, Constrained {

    private final Map<Integer, TreatmentCourse> courses = new LinkedHashMap<Integer, TreatmentCourse>();
    private final Map<String, InsurancePolicy> policies = new LinkedHashMap<String, InsurancePolicy>();
    private final List<Insurer> insurers = new ArrayList<Insurer>();
    private final Map<String, TreatmentCharge> payments = new LinkedHashMap<String, TreatmentCharge>();
    private int paymentCounter = 0;

    // ---- set-up (not part of the use case) --------------------------------------

    public void addCourse(TreatmentCourse course) {
        courses.put(course.getCourseId(), course);
    }

    public void addInsurer(Insurer insurer) {
        insurers.add(insurer);
        for (InsurancePolicy policy : insurer.getPolicies()) {
            policies.put(policy.getPolicyNo(), policy);
        }
    }

    /** Builds the invoiceId from the course and the treatment type. */
    public static String invoiceId(int courseId, TreatmentType type) {
        return courseId + ":" + type.name();
    }

    // ---- the six system operations -------------------------------------------------

    /**
     * Steps 1 and 2 (messages 1 to 14; message 5 is flow 2a).
     * context PaymentSystem::getInvoice(invoiceId: String): Bill
     * pre  PRE-01:  self.courses->exists(c | c.courseId = courseId) and course.costAgreed = true
     * post POST-01: result.outstandingBalance = course.getItems(type)->collect(calculateCost())->sum()
     *               and self.payments->exists(p | p.paymentId = result.paymentId and p.status = PENDING)
     */
    @Override
    public Bill getInvoice(String invoiceId) {
        final int courseId = parseCourseId(invoiceId);
        final TreatmentType type = parseType(invoiceId);
        Ocl.pre("PRE-01", () -> courses.containsKey(courseId) && courses.get(courseId).isCostAgreed());
        TreatmentCourse course = findTreatmentCourse(courseId);                    // 2
        if (!course.hasUnpaidItems(type)) {                                        // 3, 4
            throw new NoUnpaidItemsException("no unpaid items");                   // 5
        }
        Bill bill = course.billFor(type);
        TreatmentCharge charge = createCharge(type, nextPaymentId(), course, bill); // 6
        charge.calculateAmount();                                                  // 7 - 13
        bill.setPaymentId(charge.getPaymentId());
        payments.put(charge.getPaymentId(), charge);
        Ocl.post("POST-01", () -> Money.same(bill.getOutstandingBalance(),
                Ocl.sum(course.getItems(type), TreatmentItem::calculateCost))
                && payments.containsKey(bill.getPaymentId())
                && payments.get(bill.getPaymentId()).getStatus() == PaymentStatus.PENDING);
        return bill;                                                               // 14
    }

    /**
     * Step 3a (messages 52 to 60).
     * context PaymentSystem::checkInsuranceCover(paymentId: String, policyNo: String): Real
     * pre  PRE-02:  payment.status = PENDING
     * post POST-02: result >= 0 and result <= payment.amount and payment.status = payment.status@pre
     */
    @Override
    public double checkInsuranceCover(String paymentId, String policyNo) {
        TreatmentCharge charge = findPayment(paymentId);
        Ocl.pre("PRE-02", () -> charge.getStatus() == PaymentStatus.PENDING);
        final PaymentStatus statusBefore = charge.getStatus();
        InsurancePolicy policy = findPolicy(policyNo);
        double result = 0;
        if (policy != null && charge.getCourse().getPatient().holdsPolicy(policyNo)) {
            InsurancePayment insurancePayment = new InsurancePayment(policy, policy.getInsurer(), null);
            result = insurancePayment.checkCover(charge.getAmount(), charge.getCategory());   // 53 - 58
        }
        final double cover = result;
        Ocl.post("POST-02", () -> cover >= 0 && cover <= charge.getAmount() + 0.005
                && charge.getStatus() == statusBefore);
        return cover;
    }

    /**
     * Steps 3 to 5 (messages 15 to 37).
     * context PaymentSystem::processTreatmentPayment(request: PaymentRequest): TreatmentCharge
     * pre  PRE-03:  (payment.status = PENDING or payment.status = DECLINED) and course.hasUnpaidItems(category)
     * pre  PRE-04:  details.payerType = INSURER implies patient.policies->exists(p | p.policyNo = details.policyNo)
     * post POST-03: result.status = APPROVED or result.status = DECLINED
     * post POST-04: result.status = APPROVED implies (not course.hasUnpaidItems(category)
     *               and bill.outstandingBalance = bill.outstandingBalance@pre - result.amount)
     * post POST-05: result.status = DECLINED implies (course.hasUnpaidItems(category)
     *               and bill.outstandingBalance = bill.outstandingBalance@pre)
     */
    @Override
    public TreatmentCharge processTreatmentPayment(PaymentRequest request) {
        TreatmentCharge charge = findPayment(request.getPaymentId());
        final TreatmentCourse course = charge.getCourse();
        final TreatmentType type = TreatmentType.valueOf(charge.getCategory());
        final PaymentDetails details = request.getDetails();
        Ocl.pre("PRE-03", () -> (charge.getStatus() == PaymentStatus.PENDING
                || charge.getStatus() == PaymentStatus.DECLINED) && course.hasUnpaidItems(type));
        Ocl.pre("PRE-04", () -> Ocl.implies(details.getPayerType() == PayerType.INSURER,
                course.getPatient().holdsPolicy(details.getPolicyNo())));
        final double balanceBefore = charge.getBill().getOutstandingBalance();

        PaymentProcessor processor = selectProcessor(details);                     // 16
        charge.setProcessor(processor);                                            // 17
        boolean approved = charge.pay();                                           // 18 - 34
        if (approved) {
            course.markPaid(type);                                                 // 35
        }                                                                          // 36, 37: the charge is returned
        Ocl.post("POST-03", () -> charge.getStatus() == PaymentStatus.APPROVED
                || charge.getStatus() == PaymentStatus.DECLINED);
        Ocl.post("POST-04", () -> Ocl.implies(charge.getStatus() == PaymentStatus.APPROVED,
                !course.hasUnpaidItems(type)
                        && Money.same(charge.getBill().getOutstandingBalance(), balanceBefore - charge.getAmount())));
        Ocl.post("POST-05", () -> Ocl.implies(charge.getStatus() == PaymentStatus.DECLINED,
                course.hasUnpaidItems(type)
                        && Money.same(charge.getBill().getOutstandingBalance(), balanceBefore)));
        Ocl.assertInvariants(this);
        return charge;
    }

    /**
     * Flow 3b (messages 48 to 51). The constraints PRE-05 and POST-06 are those of TreatmentCharge::cancel().
     */
    @Override
    public void cancelPayment(String paymentId) {
        findPayment(paymentId).cancel();
    }

    /**
     * Step 6 (messages 38 to 43).
     * context PaymentSystem::getOutstandingBalance(invoiceId: String): Real
     * pre  PRE-06:  course.findBill(type)->notEmpty()
     * post POST-07: result = course.findBill(type).outstandingBalance and result >= 0
     */
    @Override
    public double getOutstandingBalance(String invoiceId) {
        final int courseId = parseCourseId(invoiceId);
        final TreatmentType type = parseType(invoiceId);
        Ocl.pre("PRE-06", () -> courses.containsKey(courseId) && courses.get(courseId).findBill(type) != null);
        Bill bill = findTreatmentCourse(courseId).findBill(type);
        double result = bill.getOutstandingBalance();
        Ocl.post("POST-07", () -> Money.same(result, bill.getOutstandingBalance()) && result >= 0);
        return result;
    }

    /**
     * Step 6 (messages 44 to 47).
     * context PaymentSystem::checkPaymentStatus(paymentId: String): PaymentStatus
     * post POST-08: result = self.payments->any(p | p.paymentId = paymentId).status
     */
    @Override
    public PaymentStatus checkPaymentStatus(String paymentId) {
        TreatmentCharge charge = findPayment(paymentId);
        PaymentStatus result = charge.getStatus();
        Ocl.post("POST-08", () -> result == payments.get(paymentId).getStatus());
        return result;
    }

    // ---- private helpers (Figure 2 of Assignment 1) ------------------------------------

    private TreatmentCourse findTreatmentCourse(int courseId) {
        return courses.get(courseId);
    }

    private InsurancePolicy findPolicy(String policyNo) {
        return policies.get(policyNo);
    }

    /**
     * Chooses the payment mechanism from the payer type: this is where the Bridge is joined at run time.
     * Creates PatientPayment or InsurancePayment (with the policy).
     */
    private PaymentProcessor selectProcessor(PaymentDetails details) {
        if (details.getPayerType() == PayerType.INSURER) {
            InsurancePolicy policy = findPolicy(details.getPolicyNo());
            return new InsurancePayment(policy, policy.getInsurer(), details.getCardNumber());
        }
        return new PatientPayment(details.getCardNumber());
    }

    /** context PaymentSystem::findPayment pre PRE-07: self.payments->exists(p | p.paymentId = paymentId) */
    private TreatmentCharge findPayment(String paymentId) {
        Ocl.pre("PRE-07", () -> payments.containsKey(paymentId));
        return payments.get(paymentId);
    }

    /** «create» of message 6: the charge class of the treatment type. */
    private TreatmentCharge createCharge(TreatmentType type, String paymentId, TreatmentCourse course, Bill bill) {
        switch (type) {
            case OPERATION:
                return new SurgeryCharge(paymentId, course, bill);
            case VACCINATION:
                return new VaccinationCharge(paymentId, course, bill);
            case CONSULTATION:
                return new ConsultationCharge(paymentId, course, bill);
            default:
                return new MedicineCharge(paymentId, course, bill);
        }
    }

    private String nextPaymentId() {
        paymentCounter++;
        return "P" + paymentCounter;
    }

    private static int parseCourseId(String invoiceId) {
        try {
            return Integer.parseInt(invoiceId.split(":")[0].trim());
        } catch (RuntimeException e) {
            throw new IllegalArgumentException("invoiceId must be courseId:TYPE but was " + invoiceId);
        }
    }

    private static TreatmentType parseType(String invoiceId) {
        String[] parts = invoiceId.split(":");
        if (parts.length != 2) {
            throw new IllegalArgumentException("invoiceId must be courseId:TYPE but was " + invoiceId);
        }
        return TreatmentType.parse(parts[1]);
    }

    // ---- access for tests and reports --------------------------------------------------

    /**
     * The reconciliation report of risk R6: for every policy, the claims that the insurer holds are compared
     * with the claims of the approved insured payments (plus claims that could not be cancelled). A line
     * is returned for each policy where the two differ; an empty list means that every claim is matched.
     */
    public List<String> reconciliationReport() {
        List<String> unmatched = new ArrayList<String>();
        for (Insurer insurer : insurers) {
            for (InsurancePolicy policy : insurer.getPolicies()) {
                double recorded = 0;
                for (TreatmentCharge charge : payments.values()) {
                    if (charge.getProcessor() instanceof InsurancePayment) {
                        InsurancePayment processor = (InsurancePayment) charge.getProcessor();
                        if (processor.getPolicy() == policy) {
                            if (charge.getStatus() == PaymentStatus.APPROVED) {
                                recorded += processor.getClaimedAmount();
                            }
                            recorded += processor.getUncancelledClaim();
                        }
                    }
                }
                double held = insurer.claimedTotal(policy.getPolicyNo());
                if (!Money.same(held, recorded)) {
                    unmatched.add(String.format("%s: the insurer holds %.2f, the payment records show %.2f",
                            policy.getPolicyNo(), held, recorded));
                }
            }
        }
        return unmatched;
    }

    public List<TreatmentCharge> getPayments() {
        return Collections.unmodifiableList(new ArrayList<TreatmentCharge>(payments.values()));
    }

    public List<TreatmentCourse> getCourses() {
        return Collections.unmodifiableList(new ArrayList<TreatmentCourse>(courses.values()));
    }

    /**
     * Invariants of the system class and, in addition, the invariants of every object it holds.
     * context PaymentSystem inv INV-16: self.payments->isUnique(paymentId)
     */
    @Override
    public List<String> violatedInvariants() {
        List<String> violated = new ArrayList<String>();
        List<TreatmentCharge> all = new ArrayList<TreatmentCharge>(payments.values());
        Ocl.check(violated, "INV-16", Ocl.isUnique(all, TreatmentCharge::getPaymentId));
        for (TreatmentCourse course : courses.values()) {
            violated.addAll(course.violatedInvariants());
            violated.addAll(course.getPatient().violatedInvariants());
            for (TreatmentItem item : course.getAllItems()) {
                violated.addAll(item.violatedInvariants());
            }
            for (Bill bill : course.getBills()) {
                violated.addAll(bill.violatedInvariants());
            }
        }
        for (Insurer insurer : insurers) {
            violated.addAll(insurer.violatedInvariants());
            for (InsurancePolicy policy : insurer.getPolicies()) {
                violated.addAll(policy.violatedInvariants());
            }
        }
        for (TreatmentCharge charge : all) {
            violated.addAll(charge.violatedInvariants());
        }
        return violated;
    }
}
