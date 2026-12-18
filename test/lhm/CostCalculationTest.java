package lhm;

import java.time.LocalDate;
import lhm.model.*;
import lhm.service.LHMSystem;
import org.junit.Before;
import org.junit.Test;
import static org.junit.Assert.*;

/** Task 3.2 - unit tests for cost calculation (BR-01, BR-03, BR-05, BR-12). */
public class CostCalculationTest extends TestBase {
    private LHMSystem sys;
    @Before public void setUp() { sys = newSystem(); }

    @Test public void finalCostSumsItemsPolymorphically() {          // 1200 + 2x80 (45 min = 2 blocks) + 4x7.50
        assertEquals(1390.00, sys.calculateFinalCost("T001"), DELTA);
    }
    @Test public void restartedTreatmentAddsRestartFeeAndExternalCharge() { // 80 + 3x20 + 300 + 50
        assertEquals(490.00, sys.calculateFinalCost("T002"), DELTA);
    }
    @Test public void restartFeeIsZeroWhenNotRestarted() {
        assertEquals(0.0, sys.findTreatment("T001").applyRestartFee(), DELTA);
        assertEquals(Treatment.RESTART_FEE, sys.findTreatment("T002").applyRestartFee(), DELTA);
    }
    @Test public void suspendedPrescriptionCostsNothing() {
        Prescription p = new Prescription("X1", "Repeat", 3, 20.0);
        assertEquals(60.0, p.getCost(), DELTA);
        p.suspend();
        assertEquals(0.0, p.getCost(), DELTA);
    }
    @Test public void consultationRoundsPartBlocksUp() {
        assertEquals(80.0, new Consultation("X2", "c", 30, 80.0).getCost(), DELTA);
        assertEquals(160.0, new Consultation("X3", "c", 31, 80.0).getCost(), DELTA);
    }
    @Test public void incompleteTreatmentCannotBeCosted_BR01() {
        assertViolation("BR-01", "pre", new Runnable() { public void run() { sys.calculateFinalCost("T003"); } });
    }
    @Test public void unknownTreatmentIsRejected_BR01() {
        assertViolation("BR-01", "post", new Runnable() { public void run() { sys.findTreatment("NOPE"); } });
    }
    @Test public void nullTreatmentIdIsRejected_BR01() {
        assertViolation("BR-01", "pre", new Runnable() { public void run() { sys.findTreatment(null); } });
    }
    @Test public void treatmentWithoutItemsViolatesMultiplicity_BR12() {
        final Treatment empty = new Treatment("TX", new Client("CX", "Test", null, "t@x"), LocalDate.of(2026, 1, 1));
        assertViolation("BR-12", "pre", new Runnable() { public void run() { empty.calculateTotal(); } });
    }
    @Test public void negativeItemCostViolatesInvariant_BR05() {
        assertViolation("BR-05", "inv", new Runnable() { public void run() { new Operation("X", "bad", "T", -1); } });
    }
    @Test public void blankDescriptionViolatesInvariant_BR05() {
        assertViolation("BR-05", "inv", new Runnable() { public void run() { new Medicine("X", " ", 1, 1); } });
    }
    @Test public void completionBeforeStartIsRejected_BR01() {
        final Treatment t = new Treatment("TY", new Client("CY", "Test", null, "t@y"), LocalDate.of(2026, 5, 1));
        t.addItem(new Operation("O", "op", "T", 10));
        assertViolation("BR-01", "pre", new Runnable() { public void run() { t.setCompletionDate(LocalDate.of(2026, 4, 1)); } });
    }
    @Test public void treatmentMustHaveAClient_BR11() {
        assertViolation("BR-11", "inv", new Runnable() { public void run() { new Treatment("TZ", null, LocalDate.now()); } });
    }
    @Test public void clientTreatmentAssociationIsConsistent_BR11() {
        Client c = data.clients.get(0);
        assertEquals(4, c.getTreatments().size());
        for (Treatment t : c.getTreatments()) assertSame(c, t.getClient());
    }

    @Test public void surchargeIsRateTimesItemTotal_BR04() {
        InsurancePolicy p100 = data.clients.get(0).getPolicies().get(0);              // P-100, rate 10%
        assertEquals(139.00, p100.calculateSurcharge(sys.findTreatment("T001").getItems()), DELTA);
        assertEquals(8.00, p100.calculateSurcharge(sys.findTreatment("T004").getItems()), DELTA);
    }
    @Test public void policyValidityDatesAreInclusive_BR04() {
        InsurancePolicy p100 = data.clients.get(0).getPolicies().get(0);
        assertTrue(p100.isValid(java.time.LocalDate.now()));
        assertFalse(p100.isValid(java.time.LocalDate.now().plusYears(2)));
    }
    @Test public void practitionerEstimateDependsOnSpecialty() {
        assertEquals(600.0, new Practitioner("D1", "A", "Surgeon").estimateCost(), DELTA);
        assertEquals(300.0, new Practitioner("D2", "B", "Consultant").estimateCost(), DELTA);
        assertEquals(150.0, new Practitioner("D3", "C", "GP").estimateCost(), DELTA);
    }
}
