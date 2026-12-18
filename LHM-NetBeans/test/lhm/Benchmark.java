package lhm;

import java.time.LocalDate;

import lhm.app.SeedData;
import lhm.billing.Bill;
import lhm.common.TreatmentType;
import lhm.insurance.InsurancePolicy;
import lhm.ocl.Ocl;
import lhm.payment.PaymentDetails;
import lhm.payment.PaymentRequest;
import lhm.payment.PaymentSystem;
import lhm.treatment.Consultation;
import lhm.treatment.Patient;
import lhm.treatment.TreatmentCourse;

/**
 * Not a unit test: a small measurement used in section 4 (maintenance and sustainability).
 * It times full payments (getInvoice + processTreatmentPayment) with the OCL checks switched on and off,
 * for systems that hold 10 and 2000 treatment courses. Run it with: java -cp ... lhm.Benchmark
 */
public class Benchmark {

    public static void main(String[] args) {
        int[] sizes = { 10, 2000 };
        int payments = 2000;
        for (int size : sizes) {
            for (boolean checks : new boolean[] { true, false }) {
                run(size, payments, checks);                       // warm-up
                double best = Double.MAX_VALUE;
                for (int repeat = 0; repeat < 5; repeat++) {
                    best = Math.min(best, run(size, payments, checks));
                }
                System.out.printf("courses in system: %5d | OCL checks %-3s | %8.1f microseconds per payment%n",
                        size, checks ? "ON" : "OFF", best);
            }
        }
        Ocl.setEnabled(true);
    }

    /** Returns the average time of one payment in microseconds. */
    private static double run(int courses, int payments, boolean checks) {
        Ocl.setEnabled(checks);
        SeedData data = new SeedData();
        PaymentSystem system = data.system;
        for (int i = 0; i < courses; i++) {
            Patient patient = new Patient("PT-B" + i, "Patient " + i, "");
            TreatmentCourse course = new TreatmentCourse(10000 + i, patient, data.drKhan, LocalDate.of(2026, 11, 1),
                    new Consultation("CO-B" + i, "check-up", 50, 10));
            data.drKhan.estimateCost(course);
            course.agreeCost();
            system.addCourse(course);
        }
        long start = System.nanoTime();
        for (int i = 0; i < payments; i++) {
            int courseId = 10000 + (i % courses);
            TreatmentCourse course = system.getCourses().get(4 + (i % courses));
            // new unpaid item so that the course can be paid again
            course.addItem(new Consultation("CO-N" + i, "follow-up", 50, 10));
            Bill bill = system.getInvoice(PaymentSystem.invoiceId(course.getCourseId(), TreatmentType.CONSULTATION));
            system.processTreatmentPayment(new PaymentRequest(bill.getPaymentId(),
                    PaymentDetails.client(SeedData.VALID_CARD)));
        }
        return (System.nanoTime() - start) / 1000.0 / payments;
    }
}
