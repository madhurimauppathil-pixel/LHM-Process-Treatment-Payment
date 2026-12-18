package lhm.app;

import java.time.LocalDate;

import lhm.insurance.InsurancePolicy;
import lhm.insurance.Insurer;
import lhm.payment.PaymentSystem;
import lhm.treatment.Consultation;
import lhm.treatment.Medicine;
import lhm.treatment.Operation;
import lhm.treatment.Patient;
import lhm.treatment.Practitioner;
import lhm.treatment.TreatmentCourse;
import lhm.treatment.Vaccination;

/**
 * Seed (test) data for the system: made-up patients, practitioners, insurers, policies and
 * treatment courses, so that every flow of the use case can be run and tested.
 * A new SeedData object gives a fresh copy of the data, so tests do not influence each other.
 *
 * Amounts of the seed data (cost of each treatment type of each course):
 *   course 1001 (Amelia):  OPERATION 2000.00, CONSULTATION 150.00, MEDICINE 30.00
 *   course 1002 (Omar):    VACCINATION 180.00, CONSULTATION 100.00, MEDICINE 20.00
 *   course 1003 (Priya):   CONSULTATION 120.00, MEDICINE 13.00 (estimate not agreed yet)
 *   course 1004 (Amelia):  OPERATION 12600.00 (above the insurer's claim limit)
 */
public class SeedData {

    public static final String VALID_CARD = "4111111111111111";
    public static final String DECLINED_CARD = "4000000000000002";

    public final PaymentSystem system = new PaymentSystem();
    public final Insurer safeLife = new Insurer("INS-1", "SafeLife Insurance");
    public final Insurer careFirst = new Insurer("INS-2", "CareFirst Insurance");
    public final Practitioner drKhan = new Practitioner("PR-01", "Dr Sara Khan");
    public final Practitioner drAdams = new Practitioner("PR-02", "Dr John Adams");
    public final Patient amelia = new Patient("PT-01", "Amelia Hart", "Asthma");
    public final Patient omar = new Patient("PT-02", "Omar Said", "None");
    public final Patient priya = new Patient("PT-03", "Priya Nair", "Penicillin allergy");
    public final InsurancePolicy policy1001;
    public final InsurancePolicy policy2002;
    public final InsurancePolicy policy9009;
    public final TreatmentCourse course1001;
    public final TreatmentCourse course1002;
    public final TreatmentCourse course1003;
    public final TreatmentCourse course1004;

    public SeedData() {
        // policies: full cover; 80% cover with surcharges; a policy that is no longer active
        policy1001 = new InsurancePolicy("POL-1001", amelia.getPatientId(), safeLife, 100, 0, 0);
        policy2002 = new InsurancePolicy("POL-2002", omar.getPatientId(), safeLife, 80, 5, 10);
        policy9009 = new InsurancePolicy("POL-9009", amelia.getPatientId(), careFirst, 100, 0, 0);
        amelia.addPolicy(policy1001);
        omar.addPolicy(policy2002);
        amelia.addPolicy(policy9009);
        careFirst.suspend("POL-9009");

        course1001 = new TreatmentCourse(1001, amelia, drKhan, LocalDate.of(2026, 10, 5),
                new Operation("OP-1", "Knee arthroscopy", 800, 2, 2));
        course1001.addItem(new Consultation("CO-1", "Pre-operative consultation", 120, 30));
        course1001.addItem(new Medicine("ME-1", "Amoxicillin 500mg tablets", 0.50, 42));
        course1001.addItem(new Medicine("ME-2", "Ibuprofen 400mg tablets", 0.30, 30));

        course1002 = new TreatmentCourse(1002, omar, drAdams, LocalDate.of(2026, 10, 12),
                new Vaccination("VA-1", "Hepatitis B", 45, 3, 15));
        course1002.addItem(new Vaccination("VA-2", "Influenza", 20, 1, 10));
        course1002.addItem(new Consultation("CO-2", "Travel health consultation", 80, 20));
        course1002.addItem(new Medicine("ME-3", "Paracetamol 500mg tablets", 0.20, 100));

        course1003 = new TreatmentCourse(1003, priya, drKhan, LocalDate.of(2026, 11, 2),
                new Consultation("CO-3", "Asthma check-up", 120, 0));
        course1003.addItem(new Medicine("ME-4", "Salbutamol inhaler", 6.50, 2));

        course1004 = new TreatmentCourse(1004, amelia, drKhan, LocalDate.of(2026, 11, 9),
                new Operation("OP-2", "Hip replacement", 3000, 4, 3));

        // the practitioner estimates the cost and the client agrees it (case study); course 1003 is not agreed
        for (TreatmentCourse course : new TreatmentCourse[] { course1001, course1002, course1004 }) {
            course.getPractitioner().estimateCost(course);
            course.agreeCost();
        }
        course1003.getPractitioner().estimateCost(course1003);

        system.addCourse(course1001);
        system.addCourse(course1002);
        system.addCourse(course1003);
        system.addCourse(course1004);
        system.addInsurer(safeLife);
        system.addInsurer(careFirst);
    }
}
