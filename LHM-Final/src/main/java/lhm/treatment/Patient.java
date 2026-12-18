package lhm.treatment;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

import lhm.insurance.InsurancePolicy;
import lhm.ocl.Constrained;
import lhm.ocl.Ocl;

/** The client of the hospital (LHM calls its patients clients). */
public class Patient implements Constrained {

    private final String patientId;
    private final String name;
    private final String medicalHistory;
    private final List<TreatmentCourse> courses = new ArrayList<TreatmentCourse>();
    private final List<InsurancePolicy> policies = new ArrayList<InsurancePolicy>();

    public Patient(String patientId, String name, String medicalHistory) {
        this.patientId = patientId;
        this.name = name;
        this.medicalHistory = medicalHistory;
    }

    public String getPatientId() {
        return patientId;
    }

    public String getName() {
        return name;
    }

    public String getMedicalHistory() {
        return medicalHistory;
    }

    public List<TreatmentCourse> getCourses() {
        return Collections.unmodifiableList(courses);
    }

    public List<InsurancePolicy> getPolicies() {
        return Collections.unmodifiableList(policies);
    }

    void addCourse(TreatmentCourse course) {
        courses.add(course);
    }

    /** Called by the InsurancePolicy constructor: the patient holds the policy. */
    public void addPolicy(InsurancePolicy policy) {
        policies.add(policy);
    }

    /** True when the patient holds a policy with this number. */
    public boolean holdsPolicy(String policyNo) {
        return Ocl.exists(policies, p -> p.getPolicyNo().equals(policyNo));
    }

    @Override
    public List<String> violatedInvariants() {
        List<String> violated = new ArrayList<String>();
        // context Patient inv INV-14: self.policies->isUnique(policyNo)
        Ocl.check(violated, "INV-14", Ocl.isUnique(policies, InsurancePolicy::getPolicyNo));
        return violated;
    }
}
