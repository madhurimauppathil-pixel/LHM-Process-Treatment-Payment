package lhm.processing;

import java.util.function.Supplier;

import lhm.common.Money;
import lhm.insurance.InsurancePolicy;
import lhm.insurance.InsurerInterface;
import lhm.insurance.InsurerTimeoutException;
import lhm.ocl.Ocl;

/**
 * Concrete implementor: the insurance policy pays its share through the Insurer and the
 * client pays the rest. It works out the cover with the policy, asks the Insurer to confirm it
 * (step 3a), claims the insurer's share, charges the client the balance and cancels the claim
 * when the balance cannot be charged (flow 4a).
 */
public class InsurancePayment implements PaymentProcessor {

    /** How many times a call to the Insurer is tried when it times out (risk R1: timeouts and retries). */
    public static final int MAX_ATTEMPTS = 3;

    private final InsurancePolicy policy;
    private final InsurerInterface insurer;
    private final PatientPayment clientPayment;
    private double claimedAmount;
    private double clientAmount;
    private double uncancelledClaim;

    public InsurancePayment(InsurancePolicy policy, InsurerInterface insurer, String cardNumber) {
        this.policy = policy;
        this.insurer = insurer;
        this.clientPayment = new PatientPayment(cardNumber);
    }

    /**
     * The cover that the Insurer approves (messages 53 to 58): 0 when the cover is not approved.
     * context InsurancePayment::checkCover(amount: Real, category: String): Real
     */
    public double checkCover(double amount, String category) {
        double cover = policy.calculateCover(amount, category);
        Boolean approved = retry(() -> insurer.verifyCover(policy.getPolicyNo(), cover), false);
        return approved ? cover : 0;
    }

    /**
     * Calls the Insurer up to MAX_ATTEMPTS times while it times out (risk R1). When every try times out,
     * the fallback is returned: the cover is not approved, so the client pays in full (contingency of R1).
     */
    private <T> T retry(Supplier<T> call, T fallback) {
        for (int attempt = 1; attempt <= MAX_ATTEMPTS; attempt++) {
            try {
                return call.get();
            } catch (InsurerTimeoutException e) {
                // try again
            }
        }
        return fallback;
    }

    /**
     * Messages 19 to 31 of Figure 3.
     * context InsurancePayment::processPayment(amount: Real, category: String): Boolean
     * pre  PRE-15:  amount > 0
     * post POST-17: result implies self.claimedAmount + self.clientAmount = amount
     * post POST-18: not result implies self.claimedAmount = 0
     */
    @Override
    public boolean processPayment(double amount, String category) {
        Ocl.pre("PRE-15", () -> amount > 0);
        claimedAmount = 0;
        clientAmount = 0;
        uncancelledClaim = 0;
        boolean result;
        double cover = checkCover(amount, category);                     // 20 - 24
        if (cover > 0 && retry(() -> insurer.submitClaim(policy.getPolicyNo(), cover), false)) {   // 25, 26
            claimedAmount = cover;
            double balance = Money.round2(amount - cover);
            if (balance > 0 && !chargeBalance(balance)) {                 // 28
                if (!cancelClaim(cover)) {                                 // 29, 30
                    uncancelledClaim = cover;                              // left for the reconciliation report (R6)
                }
                claimedAmount = 0;
                result = false;
            } else {
                clientAmount = balance;
                result = true;
            }
        } else {                                                           // 27: not covered, the client pays all
            result = clientPayment.processPayment(amount, category);
            clientAmount = result ? amount : 0;
        }
        final boolean outcome = result;
        Ocl.post("POST-17", () -> Ocl.implies(outcome, Money.same(claimedAmount + clientAmount, amount)));
        Ocl.post("POST-18", () -> Ocl.implies(!outcome, claimedAmount == 0));
        return result;
    }

    /** Charges the client the balance that the policy does not cover (message 28). */
    private boolean chargeBalance(double balance) {
        return clientPayment.processPayment(balance, "BALANCE");
    }

    /** Cancels the claim with retries; false when the Insurer never answers. */
    private boolean cancelClaim(double cover) {
        return retry(() -> {
            insurer.cancelClaim(policy.getPolicyNo(), cover);
            return true;
        }, false);
    }

    /** A claim that could not be cancelled because the Insurer did not answer (matched by the reconciliation). */
    public double getUncancelledClaim() {
        return uncancelledClaim;
    }

    public double getClaimedAmount() {
        return claimedAmount;
    }

    public double getClientAmount() {
        return clientAmount;
    }

    public InsurancePolicy getPolicy() {
        return policy;
    }
}
