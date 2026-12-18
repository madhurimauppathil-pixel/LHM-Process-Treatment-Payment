package lhm.ocl;

/**
 * Thrown when an OCL constraint (invariant, pre-condition or post-condition)
 * is not satisfied. The rule id (for example "PRE-04") links the failure to
 * the OCL statement in section 2 of the report.
 */
public class ConstraintViolationException extends RuntimeException {

    private static final long serialVersionUID = 1L;

    /** The three kinds of OCL constraint used in the design. */
    public enum Kind { INV, PRE, POST }

    private final Kind kind;
    private final String ruleId;

    public ConstraintViolationException(Kind kind, String ruleId, String detail) {
        super(ruleId + " violated" + (detail == null || detail.isEmpty() ? "" : ": " + detail));
        this.kind = kind;
        this.ruleId = ruleId;
    }

    public Kind getKind() {
        return kind;
    }

    public String getRuleId() {
        return ruleId;
    }
}
