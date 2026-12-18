package lhm.ocl;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;

import org.junit.After;
import org.junit.Test;

import lhm.TestSupport;

/** Tests of the OCL helper library (Task 2): the Java versions of the OCL operators. */
public class OclTest {

    @After
    public void switchChecksOn() {
        Ocl.setEnabled(true);
    }

    @Test
    public void impliesFollowsTheOclTruthTable() {
        assertTrue(Ocl.implies(false, false));
        assertTrue(Ocl.implies(false, true));
        assertTrue(Ocl.implies(true, true));
        assertFalse(Ocl.implies(true, false));
    }

    @Test
    public void collectionOperations() {
        List<Integer> numbers = Arrays.asList(1, 2, 3);
        assertTrue(Ocl.forAll(numbers, n -> n > 0));
        assertFalse(Ocl.forAll(numbers, n -> n > 1));
        assertTrue(Ocl.exists(numbers, n -> n == 3));
        assertFalse(Ocl.exists(numbers, n -> n == 4));
        assertEquals(6.0, Ocl.sum(numbers, Integer::doubleValue), TestSupport.DELTA);
        assertEquals(0.0, Ocl.sum(Collections.<Integer>emptyList(), Integer::doubleValue), TestSupport.DELTA);
    }

    @Test
    public void forAllOnEmptyCollectionIsTrueAndExistsIsFalse() {
        assertTrue(Ocl.forAll(new ArrayList<String>(), s -> false));
        assertFalse(Ocl.exists(new ArrayList<String>(), s -> true));
    }

    @Test
    public void isUniqueDetectsDuplicates() {
        assertTrue(Ocl.isUnique(Arrays.asList("a", "b"), s -> s));
        assertFalse(Ocl.isUnique(Arrays.asList("a", "b", "a"), s -> s));
    }

    @Test
    public void notEmptyForTextObjectsAndCollections() {
        assertTrue(Ocl.notEmpty("x"));
        assertFalse(Ocl.notEmpty("  "));
        assertFalse(Ocl.notEmpty((String) null));
        assertTrue(Ocl.notEmpty(new Object()));
        assertFalse(Ocl.notEmpty((Object) null));
        assertTrue(Ocl.notEmpty(Arrays.asList(1)));
        assertFalse(Ocl.notEmpty(new ArrayList<Integer>()));
    }

    @Test
    public void failedConditionsThrowWithKindAndId() {
        try {
            Ocl.pre("PRE-99", () -> false);
        } catch (ConstraintViolationException e) {
            assertEquals(ConstraintViolationException.Kind.PRE, e.getKind());
            assertEquals("PRE-99", e.getRuleId());
        }
        TestSupport.assertViolates("POST-99", () -> Ocl.post("POST-99", () -> false));
        TestSupport.assertViolates("INV-99", () -> Ocl.inv("INV-99", () -> false));
        Ocl.pre("PRE-99", () -> true);
    }

    @Test
    public void assertInvariantsReportsTheFirstViolatedInvariant() {
        Constrained broken = () -> Arrays.asList("INV-77", "INV-78");
        TestSupport.assertViolates("INV-77", () -> Ocl.assertInvariants(broken));
        Ocl.assertInvariants(() -> new ArrayList<String>());
    }

    @Test
    public void disabledChecksAreNotEvaluated() {
        Ocl.setEnabled(false);
        assertFalse(Ocl.isEnabled());
        boolean[] evaluated = { false };
        Ocl.pre("PRE-99", () -> {
            evaluated[0] = true;
            return false;
        });
        assertFalse("the condition must not be evaluated when checks are off", evaluated[0]);
    }
}
