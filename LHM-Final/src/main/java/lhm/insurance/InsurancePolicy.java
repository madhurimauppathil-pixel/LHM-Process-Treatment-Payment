package lhm.insurance;

import java.util.ArrayList;
import java.util.List;

import lhm.common.Money;
import lhm.common.TreatmentType;
import lhm.ocl.Constrained;
import lhm.ocl.Ocl;

/**
 * An insurance policy: holds the cover rule (coverage percent) and the surcharges
 * by treatment type and medicine (case study). It is held by one patient and
 * issued by one insurer. The package does not depend on the treatment package:
 * the holder is kept as an id, and the Patient object holds the policy.
 */
public class InsurancePolicy implements Constrained {

    /** The category name used by the medicine surcharge (equal to TreatmentType.MEDICINE.name()). */
    public static final String MEDICINE_CATEGORY = "MEDICINE";

    private final String policyNo;
    private final String patientId;
    private final Insurer insurer;
    private final double coveragePercent;
    private final double treatmentSurcharge;
    private final double medicineSurcharge;

    public InsurancePolicy(String policyNo, String patientId, Insurer insurer, double coveragePercent,
            double treatmentSurcharge, double medicineSurcharge) {
        this.policyNo = policyNo;
        this.patientId = patientId;
        this.insurer = insurer;
        this.coveragePercent = coveragePercent;
        this.treatmentSurcharge = treatmentSurcharge;
        this.medicineSurcharge = medicineSurcharge;
        Ocl.assertInvariants(this);
        insurer.issue(this);
    }

    /**
     * The surcharge (in percent) that the policy adds for a treatment type (message 21).
     * Medicine has its own surcharge; the other types share the treatment surcharge.
     */
    public double applySurcharge(String category) {
        return MEDICINE_CATEGORY.equals(category) ? medicineSurcharge : treatmentSurcharge;
    }

    /**
     * The amount that the policy covers (messages 20 to 22): the surcharge is added to the amount first,
     * then the coverage percent is applied; the cover never goes above the amount itself.
     * context InsurancePolicy::calculateCover(amount: Real, category: String): Real
     * pre  PRE-14:  amount > 0
     * post POST-16: result >= 0 and result <= amount
     */
    public double calculateCover(double amount, String category) {
        Ocl.pre("PRE-14", () -> amount > 0);
        double withSurcharge = amount * (1 + applySurcharge(category) / 100.0);
        double result = Money.round2(Math.min(amount, withSurcharge * coveragePercent / 100.0));
        Ocl.post("POST-16", () -> result >= 0 && result <= amount);
        return result;
    }

    public String getPolicyNo() {
        return policyNo;
    }

    /** The id of the patient who holds the policy (the Patient object holds the policy itself). */
    public String getPatientId() {
        return patientId;
    }

    public Insurer getInsurer() {
        return insurer;
    }

    public double getCoveragePercent() {
        return coveragePercent;
    }

    public double getTreatmentSurcharge() {
        return treatmentSurcharge;
    }

    public double getMedicineSurcharge() {
        return medicineSurcharge;
    }

    @Override
    public List<String> violatedInvariants() {
        List<String> violated = new ArrayList<String>();
        // context InsurancePolicy inv INV-10: self.coveragePercent >= 0 and self.coveragePercent <= 100
        Ocl.check(violated, "INV-10", coveragePercent >= 0 && coveragePercent <= 100);
        // context InsurancePolicy inv INV-11: self.treatmentSurcharge >= 0 and self.medicineSurcharge >= 0
        Ocl.check(violated, "INV-11", treatmentSurcharge >= 0 && medicineSurcharge >= 0);
        return violated;
    }
}
