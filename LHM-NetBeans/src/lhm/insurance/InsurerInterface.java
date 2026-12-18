package lhm.insurance;

/** The only way LHM reaches the external Insurer (Figure 2 of Assignment 1). */
public interface InsurerInterface {

    /** The coverage decision: true when the insurer approves the cover of this amount. */
    boolean verifyCover(String policyNo, double amount);

    /** Claims the insurer's share; false when the insurer does not accept the claim. */
    boolean submitClaim(String policyNo, double amount);

    /** Cancels a claim that was submitted earlier. */
    void cancelClaim(String policyNo, double amount);
}
