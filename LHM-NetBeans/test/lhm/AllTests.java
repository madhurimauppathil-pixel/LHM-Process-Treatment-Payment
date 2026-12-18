package lhm;

import org.junit.runner.RunWith;
import org.junit.runners.Suite;

/** Runs every test class: java -cp ... org.junit.runner.JUnitCore lhm.AllTests */
@RunWith(Suite.class)
@Suite.SuiteClasses({
        lhm.ocl.OclTest.class,
        lhm.treatment.TreatmentItemTest.class,
        lhm.treatment.TreatmentCourseTest.class,
        lhm.treatment.TreatmentChargeTest.class,
        lhm.billing.BillTest.class,
        lhm.insurance.InsurancePolicyTest.class,
        lhm.insurance.InsurerTest.class,
        lhm.processing.ProcessorTest.class,
        lhm.processing.InsurerFailureTest.class,
        lhm.payment.PaymentSystemTest.class,
        lhm.payment.ReconciliationTest.class,
        lhm.payment.BridgeCombinationsTest.class,
        lhm.payment.BridgeExtensibilityTest.class,
        lhm.OclRuleCoverageTest.class
})
public class AllTests {
}
