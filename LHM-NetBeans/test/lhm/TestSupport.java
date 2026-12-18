package lhm;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.fail;

import java.lang.reflect.Field;
import java.util.ArrayList;
import java.util.List;

import lhm.insurance.InsurerInterface;
import lhm.ocl.ConstraintViolationException;

/** Helpers shared by the tests. */
public final class TestSupport {

    public static final double DELTA = 0.001;

    private TestSupport() {
    }

    /** Checks that the code violates exactly the OCL rule with this id (INV-xx, PRE-xx or POST-xx). */
    public static void assertViolates(String ruleId, Runnable code) {
        try {
            code.run();
        } catch (ConstraintViolationException e) {
            assertEquals(ruleId, e.getRuleId());
            return;
        }
        fail("Expected " + ruleId + " to be violated, but nothing was thrown");
    }

    /** Changes a private field, to put an object into an invalid state so that an invariant check can find it. */
    public static void setField(Object target, String name, Object value) {
        Class<?> type = target.getClass();
        while (type != null) {
            try {
                Field field = type.getDeclaredField(name);
                field.setAccessible(true);
                field.set(target, value);
                return;
            } catch (NoSuchFieldException e) {
                type = type.getSuperclass();
            } catch (IllegalAccessException e) {
                throw new IllegalStateException(e);
            }
        }
        throw new IllegalArgumentException("No field " + name);
    }

    /** A test double for the external Insurer: the answers are set by the test and every call is recorded. */
    public static class FakeInsurer implements InsurerInterface {
        public boolean approveCover = true;
        public boolean acceptClaim = true;
        public final List<String> calls = new ArrayList<String>();

        @Override
        public boolean verifyCover(String policyNo, double amount) {
            calls.add("verifyCover(" + policyNo + "," + String.format("%.2f", amount) + ")");
            return approveCover;
        }

        @Override
        public boolean submitClaim(String policyNo, double amount) {
            calls.add("submitClaim(" + policyNo + "," + String.format("%.2f", amount) + ")");
            return acceptClaim;
        }

        @Override
        public void cancelClaim(String policyNo, double amount) {
            calls.add("cancelClaim(" + policyNo + "," + String.format("%.2f", amount) + ")");
        }
    }
}
