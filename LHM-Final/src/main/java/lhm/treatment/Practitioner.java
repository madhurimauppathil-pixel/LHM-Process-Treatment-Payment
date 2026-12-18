package lhm.treatment;

import lhm.common.Money;
import lhm.ocl.Ocl;

/** The contact practitioner, who estimates the cost of the treatment (case study). */
public class Practitioner {

    private final String practitionerId;
    private final String name;

    public Practitioner(String practitionerId, String name) {
        this.practitionerId = practitionerId;
        this.name = name;
    }

    public String getPractitionerId() {
        return practitionerId;
    }

    public String getName() {
        return name;
    }

    /**
     * context Practitioner::estimateCost(course: TreatmentCourse): Real
     * pre PRE-13:  course.practitioner = self
     * post POST-15: result = course.items->collect(calculateCost())->sum() and course.estimatedCost = result
     */
    public double estimateCost(TreatmentCourse course) {
        Ocl.pre("PRE-13", () -> course.getPractitioner() == this);
        double result = course.estimateCost();
        Ocl.post("POST-15", () -> Money.same(result, Ocl.sum(course.getAllItems(), TreatmentItem::calculateCost))
                && Money.same(course.getEstimatedCost(), result));
        return result;
    }
}
