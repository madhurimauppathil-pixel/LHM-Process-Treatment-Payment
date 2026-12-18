package lhm.treatment;

import static lhm.TestSupport.DELTA;
import static lhm.TestSupport.assertViolates;
import static lhm.TestSupport.setField;
import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertSame;
import static org.junit.Assert.assertTrue;

import java.time.LocalDate;

import org.junit.Before;
import org.junit.Test;

import lhm.app.SeedData;
import lhm.billing.Bill;
import lhm.common.TreatmentType;

/** Unit tests of TreatmentCourse and Practitioner (INV-01 to INV-05, PRE-11 to PRE-13, PRE-18). */
public class TreatmentCourseTest {

    private SeedData data;
    private TreatmentCourse course;

    @Before
    public void setUp() {
        data = new SeedData();
        course = data.course1001;
    }

    @Test
    public void aCourseOwnsItsItems() {
        assertEquals(4, course.getAllItems().size());
        assertEquals(PaidStatus.UNPAID, course.getPaymentStatus());
    }

    @Test
    public void getItemsReturnsOnlyUnpaidItemsOfTheType() {
        assertEquals(1, course.getItems(TreatmentType.OPERATION).size());
        assertEquals(2, course.getItems(TreatmentType.MEDICINE).size());
        assertEquals(0, course.getItems(TreatmentType.VACCINATION).size());
    }

    @Test
    public void hasUnpaidItemsAndMarkPaid() {
        assertTrue(course.hasUnpaidItems(TreatmentType.MEDICINE));
        course.markPaid(TreatmentType.MEDICINE);
        assertFalse(course.hasUnpaidItems(TreatmentType.MEDICINE));
        assertTrue(course.hasUnpaidItems(TreatmentType.OPERATION));
        assertEquals(PaidStatus.PARTLY_PAID, course.getPaymentStatus());
    }

    @Test
    public void courseIsPaidWhenEveryTypeIsPaid() {
        course.markPaid(TreatmentType.OPERATION);
        course.markPaid(TreatmentType.CONSULTATION);
        course.markPaid(TreatmentType.MEDICINE);
        assertEquals(PaidStatus.PAID, course.getPaymentStatus());
    }

    @Test
    public void markPaidNeedsAnItemOfThatType() {
        assertViolates("PRE-12", () -> course.markPaid(TreatmentType.VACCINATION));
    }

    @Test
    public void addItemAddsOneItem() {
        course.addItem(new Medicine("ME-5", "Vitamin D", 0.1, 10));
        assertEquals(5, course.getAllItems().size());
        assertEquals(3, course.getItems(TreatmentType.MEDICINE).size());
    }

    @Test
    public void addItemRejectsNullAndDuplicate() {
        assertViolates("PRE-11", () -> course.addItem(null));
        TreatmentItem existing = course.getAllItems().get(0);
        assertViolates("PRE-11", () -> course.addItem(existing));
    }

    @Test
    public void addingAnUnpaidItemAfterPaymentMakesTheTypeUnpaidAgain() {
        course.markPaid(TreatmentType.MEDICINE);
        course.addItem(new Medicine("ME-5", "Vitamin D", 0.1, 10));
        assertTrue(course.hasUnpaidItems(TreatmentType.MEDICINE));
    }

    @Test
    public void estimateCostIsTheSumOfTheItemCosts() {
        assertEquals(2180.0, course.estimateCost(), DELTA);       // 2000 + 150 + 21 + 9
        assertEquals(2180.0, course.getEstimatedCost(), DELTA);
    }

    @Test
    public void onlyTheContactPractitionerEstimatesTheCost() {
        assertViolates("PRE-13", () -> data.drAdams.estimateCost(course));
        assertEquals(2180.0, data.drKhan.estimateCost(course), DELTA);
    }

    @Test
    public void theClientAgreesTheCostAfterTheEstimate() {
        TreatmentCourse fresh = new TreatmentCourse(2001, data.priya, data.drKhan, LocalDate.of(2026, 11, 20),
                new Consultation("CO-9", "c", 50, 0));
        assertViolates("PRE-18", fresh::agreeCost);
        fresh.estimateCost();
        fresh.agreeCost();
        assertTrue(fresh.isCostAgreed());
    }

    @Test
    public void billsAreCreatedOncePerTreatmentType() {
        assertNull(course.findBill(TreatmentType.MEDICINE));
        Bill first = course.billFor(TreatmentType.MEDICINE);
        assertSame(first, course.billFor(TreatmentType.MEDICINE));
        assertSame(first, course.findBill(TreatmentType.MEDICINE));
        assertNotNull(course.billFor(TreatmentType.OPERATION));
        assertEquals(2, course.getBills().size());
        assertTrue(course.violatedInvariants().isEmpty());
    }

    @Test
    public void completingTheCourseRecordsFinalCostAndDate() {
        course.complete(LocalDate.of(2026, 12, 1));
        assertEquals(CourseStatus.COMPLETED, course.getStatus());
        assertEquals(2180.0, course.getFinalCost(), DELTA);
        assertEquals(LocalDate.of(2026, 12, 1), course.getEndDate());
    }

    @Test
    public void completionDateBeforeStartViolatesInvariant() {
        assertViolates("INV-05", () -> course.complete(LocalDate.of(2026, 1, 1)));
    }

    @Test
    public void aCourseNeedsAtLeastOneItemAndBothPeople() {
        assertViolates("INV-01", () -> new TreatmentCourse(3001, data.priya, data.drKhan, LocalDate.now(), null));
        assertViolates("INV-02", () -> new TreatmentCourse(3002, null, data.drKhan, LocalDate.now(),
                new Consultation("CO-8", "c", 10, 0)));
        assertViolates("INV-02", () -> new TreatmentCourse(3003, data.priya, null, LocalDate.now(),
                new Consultation("CO-8", "c", 10, 0)));
    }

    @Test
    public void invariantsFindInvalidStates() {
        setField(course, "costAgreed", true);
        setField(course, "estimatedCost", 0.0);
        assertTrue(course.violatedInvariants().contains("INV-03"));
        setField(course, "practitioner", null);
        assertTrue(course.violatedInvariants().contains("INV-02"));
    }

    @Test
    public void duplicateBillsViolateInv04() {
        course.billFor(TreatmentType.MEDICINE);
        setField(course, "bills", new java.util.ArrayList<Bill>(java.util.Arrays.asList(
                new Bill("x", TreatmentType.MEDICINE), new Bill("y", TreatmentType.MEDICINE))));
        assertTrue(course.violatedInvariants().contains("INV-04"));
    }
}
