package lhm.insurance;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

import lhm.common.Money;
import lhm.ocl.Constrained;
import lhm.ocl.Ocl;

/**
 * The company that issues policies. The real insurer's system is external, so this class
 * simulates it: it approves a cover when the policy was issued by it, is active and the
 * amount is not above its claim limit.
 */
public class Insurer implements InsurerInterface, Constrained {

    /** The largest single cover that this insurer accepts (assumption of the simulation). */
    public static final double CLAIM_LIMIT = 5000.0;

    private final String insurerId;
    private final String name;
    private final List<InsurancePolicy> policies = new ArrayList<InsurancePolicy>();
    private final Set<String> suspended = new HashSet<String>();
    private final Map<String, Double> claimed = new HashMap<String, Double>();

    public Insurer(String insurerId, String name) {
        this.insurerId = insurerId;
        this.name = name;
    }

    /** Called by the InsurancePolicy constructor: the insurer issues the policy. */
    public void issue(InsurancePolicy policy) {
        policies.add(policy);
    }

    /** A policy that is no longer active is not covered (flow 3a.3). */
    public void suspend(String policyNo) {
        suspended.add(policyNo);
    }

    public boolean hasIssued(String policyNo) {
        return Ocl.exists(policies, p -> p.getPolicyNo().equals(policyNo));
    }

    public boolean isActive(String policyNo) {
        return hasIssued(policyNo) && !suspended.contains(policyNo);
    }

    @Override
    public boolean verifyCover(String policyNo, double amount) {
        return isActive(policyNo) && amount > 0 && amount <= CLAIM_LIMIT;
    }

    /**
     * context Insurer::submitClaim(policyNo: String, amount: Real): Boolean
     * pre  PRE-16:  self.policies->exists(p | p.policyNo = policyNo)
     * post POST-19: result implies self.claimedTotal(policyNo) = self.claimedTotal(policyNo)@pre + amount
     */
    @Override
    public boolean submitClaim(String policyNo, double amount) {
        Ocl.pre("PRE-16", () -> hasIssued(policyNo));
        final double before = claimedTotal(policyNo);
        boolean accepted = verifyCover(policyNo, amount);
        if (accepted) {
            claimed.put(policyNo, Money.round2(before + amount));
        }
        Ocl.post("POST-19", () -> Ocl.implies(accepted, Money.same(claimedTotal(policyNo), before + amount)));
        return accepted;
    }

    /**
     * context Insurer::cancelClaim(policyNo: String, amount: Real)
     * pre  PRE-17:  self.claimedTotal(policyNo) >= amount
     * post POST-20: self.claimedTotal(policyNo) = self.claimedTotal(policyNo)@pre - amount
     */
    @Override
    public void cancelClaim(String policyNo, double amount) {
        Ocl.pre("PRE-17", () -> claimedTotal(policyNo) + 0.005 >= amount);
        final double before = claimedTotal(policyNo);
        claimed.put(policyNo, Math.max(0, Money.round2(before - amount)));
        Ocl.post("POST-20", () -> Money.same(claimedTotal(policyNo), before - amount));
    }

    /** The total of the claims that are currently held for a policy. */
    public double claimedTotal(String policyNo) {
        Double value = claimed.get(policyNo);
        return value == null ? 0 : value;
    }

    public String getInsurerId() {
        return insurerId;
    }

    public String getName() {
        return name;
    }

    public List<InsurancePolicy> getPolicies() {
        return java.util.Collections.unmodifiableList(policies);
    }

    @Override
    public List<String> violatedInvariants() {
        List<String> violated = new ArrayList<String>();
        // context Insurer inv INV-17: self.policies->forAll(p | p.insurer = self)
        Ocl.check(violated, "INV-17", Ocl.forAll(policies, p -> p.getInsurer() == this));
        return violated;
    }
}
