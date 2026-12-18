package lhm.ocl;

import java.util.List;

/**
 * Implemented by every class that has OCL invariants ("context X inv: ...").
 * The method returns the ids of the invariants that do not hold at the moment;
 * an empty list means that the object is in a valid state.
 */
public interface Constrained {
    List<String> violatedInvariants();
}
