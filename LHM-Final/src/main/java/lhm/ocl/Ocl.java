package lhm.ocl;

import java.util.Collection;
import java.util.List;
import java.util.function.BooleanSupplier;
import java.util.function.Function;
import java.util.function.Predicate;
import java.util.function.ToDoubleFunction;

/**
 * Small library that lets the Java code follow the OCL text of Task 2 closely.
 *
 * <ul>
 *   <li>inv / pre / post check a constraint and throw ConstraintViolationException;</li>
 *   <li>implies, forAll, exists, sum, isUnique, notEmpty and isEmpty are the Java
 *       counterparts of the OCL operators and collection operations;</li>
 *   <li>the checks can be switched off (setEnabled(false)) and are then not even evaluated,
 *       because every condition is passed as a lambda.</li>
 * </ul>
 */
public final class Ocl {

    private static volatile boolean enabled = true;

    private Ocl() {
    }

    public static void setEnabled(boolean value) {
        enabled = value;
    }

    public static boolean isEnabled() {
        return enabled;
    }

    // ---- constraint checks ---------------------------------------------------

    /** context X inv: condition */
    public static void inv(String id, BooleanSupplier condition) {
        if (enabled && !condition.getAsBoolean()) {
            throw new ConstraintViolationException(ConstraintViolationException.Kind.INV, id, null);
        }
    }

    /** Checks all invariants of one object (context X inv: ...). */
    public static void assertInvariants(Constrained object) {
        if (!enabled) {
            return;
        }
        List<String> violated = object.violatedInvariants();
        if (!violated.isEmpty()) {
            throw new ConstraintViolationException(ConstraintViolationException.Kind.INV, violated.get(0),
                    object.getClass().getSimpleName());
        }
    }

    /** context X::op() pre: condition */
    public static void pre(String id, BooleanSupplier condition) {
        if (enabled && !condition.getAsBoolean()) {
            throw new ConstraintViolationException(ConstraintViolationException.Kind.PRE, id, null);
        }
    }

    /** context X::op() post: condition */
    public static void post(String id, BooleanSupplier condition) {
        if (enabled && !condition.getAsBoolean()) {
            throw new ConstraintViolationException(ConstraintViolationException.Kind.POST, id, null);
        }
    }

    /** Used inside violatedInvariants(): records the id when the condition is false. */
    public static void check(List<String> violated, String id, boolean holds) {
        if (!holds) {
            violated.add(id);
        }
    }

    // ---- OCL operators and collection operations -----------------------------

    /** a implies b */
    public static boolean implies(boolean a, boolean b) {
        return !a || b;
    }

    /** collection->forAll(x | predicate) */
    public static <T> boolean forAll(Collection<T> collection, Predicate<T> predicate) {
        for (T item : collection) {
            if (!predicate.test(item)) {
                return false;
            }
        }
        return true;
    }

    /** collection->exists(x | predicate) */
    public static <T> boolean exists(Collection<T> collection, Predicate<T> predicate) {
        for (T item : collection) {
            if (predicate.test(item)) {
                return true;
            }
        }
        return false;
    }

    /** collection->collect(f)->sum() */
    public static <T> double sum(Collection<T> collection, ToDoubleFunction<T> function) {
        double total = 0;
        for (T item : collection) {
            total += function.applyAsDouble(item);
        }
        return total;
    }

    /** collection->isUnique(f) */
    public static <T, K> boolean isUnique(Collection<T> collection, Function<T, K> function) {
        java.util.Set<K> seen = new java.util.HashSet<K>();
        for (T item : collection) {
            if (!seen.add(function.apply(item))) {
                return false;
            }
        }
        return true;
    }

    /** text->notEmpty() */
    public static boolean notEmpty(String text) {
        return text != null && !text.trim().isEmpty();
    }

    /** object->notEmpty() (a single object is a set with one element, or an empty set when it is null) */
    public static boolean notEmpty(Object object) {
        return object != null;
    }

    /** collection->notEmpty() */
    public static boolean notEmpty(Collection<?> collection) {
        return collection != null && !collection.isEmpty();
    }
}
