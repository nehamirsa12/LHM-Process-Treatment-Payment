package lhm;

import java.time.LocalDate;
import lhm.model.*;
import lhm.payment.*;
import lhm.service.LHMSystem;
import org.junit.Before;
import org.junit.Test;
import static org.junit.Assert.*;

/** Task 3.3 - tests derived directly from the OCL catalogue (pre, post, invariants, multiplicities). */
public class OclConstraintTest extends TestBase {
    private LHMSystem sys;
    @Before public void setUp() { sys = newSystem(); }

    // ---- preconditions of makePayment ----
    @Test public void pre_BR01_treatmentMustBeCompleted() {
        assertViolation("BR-01", "pre", new Runnable() { public void run() { sys.makePayment("T003", PayerType.SELF, PaymentMethod.CARD); } });
    }
    @Test public void pre_BR08_cannotPayTwice() {
        sys.makePayment("T004", PayerType.SELF, PaymentMethod.CARD);
        assertViolation("BR-08", "pre", new Runnable() { public void run() { sys.makePayment("T004", PayerType.SELF, PaymentMethod.CARD); } });
    }
    @Test public void pre_BR10_clientCannotChooseInsurerClaimChannel() {
        assertViolation("BR-10", "pre", new Runnable() { public void run() { sys.makePayment("T004", PayerType.SELF, PaymentMethod.INSURER_CLAIM); } });
    }
    @Test public void pre_BR10_nullPayerOrMethodRejected() {
        assertViolation("BR-10", "pre", new Runnable() { public void run() { sys.makePayment("T004", null, PaymentMethod.CARD); } });
        assertViolation("BR-10", "pre", new Runnable() { public void run() { sys.makePayment("T004", PayerType.SELF, null); } });
    }
    @Test public void pre_BR10_cannotCancelPaidPayment() {
        final Payment p = sys.makePayment("T004", PayerType.SELF, PaymentMethod.CARD);
        assertViolation("BR-10", "pre", new Runnable() { public void run() { sys.cancelPayment(p.getPaymentId()); } });
    }
    @Test public void pre_BR10_receiptOnlyForPaidPayment() {
        LHMSystem failing = newSystem(new CardProcessor(3), new BankTransferProcessor());
        final LHMSystem f = failing;
        final Payment p = f.makePayment("T004", PayerType.SELF, PaymentMethod.CARD);
        assertViolation("BR-10", "pre", new Runnable() { public void run() { f.issueReceipt(p.getPaymentId()); } });
    }
    @Test public void pre_BR10_unknownPaymentId() {
        assertViolation("BR-10", "pre", new Runnable() { public void run() { sys.getPaymentStatus("PAY-9999"); } });
    }
    @Test public void pre_BR09_invoiceCannotBeOverpaid() {
        final Payment p = sys.makePayment("T004", PayerType.SELF, PaymentMethod.CARD);   // invoice settled
        final Invoice inv = p.getInvoice();
        assertViolation("BR-09", "pre", new Runnable() { public void run() {
            inv.addPayment(new ClientPayment("X", data.clients.get(0), 1.0, inv, new CardProcessor(), LocalDate.now())); } });
    }
    @Test public void pre_BR09_invoiceCannotBeClosedBeforeSettled() {
        Treatment t = sys.findTreatment("T004");
        final Invoice inv = new Invoice("INV-X", t, LocalDate.now());
        inv.generateInvoice(80.0);
        assertViolation("BR-09", "pre", new Runnable() { public void run() { inv.markPaid(); } });
    }
    @Test public void pre_BR02_invoiceNeedsCompletedTreatment() {
        final Treatment inProgress = sys.findTreatment("T003");
        assertViolation("BR-02", "pre", new Runnable() { public void run() { new Invoice("INV-Y", inProgress, LocalDate.now()); } });
    }

    // ---- postconditions ----
    @Test public void post_BR10_resultEndsPaidOrFailed() {
        Payment ok = sys.makePayment("T004", PayerType.SELF, PaymentMethod.CARD);
        assertTrue(PaymentStatus.PAID.equals(ok.getStatus()) || PaymentStatus.FAILED.equals(ok.getStatus()));
        LHMSystem failing = newSystem(new CardProcessor(5), new BankTransferProcessor());
        Payment bad = failing.makePayment("T004", PayerType.SELF, PaymentMethod.CARD);
        assertTrue(PaymentStatus.PAID.equals(bad.getStatus()) || PaymentStatus.FAILED.equals(bad.getStatus()));
    }
    @Test public void post_BR07_attemptsNeverExceedThree() {
        LHMSystem failing = newSystem(new CardProcessor(100), new BankTransferProcessor());
        Payment p = failing.makePayment("T004", PayerType.SELF, PaymentMethod.CARD);
        assertTrue(p.getAttempts() <= Payment.MAX_AUTH_ATTEMPTS);
    }
    @Test public void post_BR08_paymentMarksInvoiceAndTreatmentPaid() {
        Payment p = sys.makePayment("T001", PayerType.SELF, PaymentMethod.BANK_TRANSFER);
        assertTrue(p.getInvoice().isPaid());
        assertTrue(sys.findTreatment("T001").isPaid());
    }
    @Test public void post_BR06_insuredPlusExcessEqualsInvoiceTotal() {
        Payment p = sys.makePayment("T001", PayerType.INSURANCE, PaymentMethod.CARD);
        assertEquals(p.getInvoice().getTotal(), paidAmount(p.getInvoice()), DELTA);
    }
    // ---- invariants ----
    @Test public void inv_BR04_surchargeRateBetweenZeroAndOne() {
        final Client c = new Client("C2", "Test", null, "t@t");
        final Insurer i = new Insurer("I2", "X", "u");
        assertViolation("BR-04", "inv", new Runnable() { public void run() {
            new InsurancePolicy("P", c, i, LocalDate.of(2026, 1, 1), LocalDate.of(2026, 12, 31), 100, 1.5); } });
        assertViolation("BR-04", "inv", new Runnable() { public void run() {
            new InsurancePolicy("P", c, i, LocalDate.of(2026, 1, 1), LocalDate.of(2026, 12, 31), 100, -0.1); } });
    }
    @Test public void inv_BR04_validFromNotAfterValidTo() {
        final Client c = new Client("C3", "Test", null, "t@t");
        final Insurer i = new Insurer("I3", "X", "u");
        assertViolation("BR-04", "inv", new Runnable() { public void run() {
            new InsurancePolicy("P", c, i, LocalDate.of(2026, 12, 31), LocalDate.of(2026, 1, 1), 100, 0.1); } });
    }
    @Test public void inv_BR07_paymentAmountMustBePositive() {
        final Treatment t = sys.findTreatment("T004");
        final Invoice inv = new Invoice("INV-Z", t, LocalDate.now());
        assertViolation("BR-07", "inv", new Runnable() { public void run() {
            new ClientPayment("P", t.getClient(), 0, inv, new CardProcessor(), LocalDate.now()); } });
    }
    @Test public void inv_BR06_insuredAmountCannotExceedCoverLimit() {
        final InsurancePolicy pol = data.clients.get(0).getPolicies().get(0);
        final Treatment t = sys.findTreatment("T001");
        final Invoice inv = new Invoice("INV-W", t, LocalDate.now());
        inv.generateInvoice(5000);
        assertViolation("BR-06", "inv", new Runnable() { public void run() {
            new InsurancePayment("P", pol, 2000, 3000, inv, new InsurerClaimProcessor(), LocalDate.now()); } });
    }
    @Test public void pre_BR06_insurerClaimMustBePositive() {
        final Insurer ins = data.insurer;
        assertViolation("BR-06", "pre", new Runnable() { public void run() { ins.submitClaim(0); } });
    }

    // ---- multiplicities ----
    @Test public void multiplicity_clientMayHaveManyPoliciesAndTreatments() {
        Client c = data.clients.get(0);
        assertEquals(2, c.getPolicies().size());       // 0..*
        assertEquals(4, c.getTreatments().size());     // 0..*
    }
    @Test public void multiplicity_treatmentHasAtMostOneInvoice() {
        Payment p = sys.makePayment("T004", PayerType.SELF, PaymentMethod.CARD);
        assertSame(p.getInvoice(), sys.findTreatment("T004").getInvoice());   // 0..1
    }
}
