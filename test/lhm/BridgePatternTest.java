package lhm;

import java.time.LocalDate;
import java.util.*;
import lhm.model.*;
import lhm.payment.*;
import lhm.service.*;
import org.junit.Test;
import static org.junit.Assert.*;

/** Task 3.2 - the Bridge pattern makes the payment logic testable with a mock processor. */
public class BridgePatternTest extends TestBase {

    /** Hand-written mock implementing the Implementor interface; records every call. */
    static class MockProcessor implements PaymentProcessor {
        final List<String> calls = new ArrayList<String>();
        final boolean approve;
        MockProcessor(boolean approve) { this.approve = approve; }
        public boolean authorise(double amount, String ref) { calls.add("authorise"); return approve; }
        public TxResult execute(double amount) { calls.add("execute"); return new TxResult(true, "MOCK-1", "ok"); }
        public boolean refund(String txnId) { calls.add("refund"); return true; }
        public String getProcessorName() { return "MockProcessor"; }
    }

    private Invoice newInvoice(LHMSystem sys) {
        Treatment t = sys.findTreatment("T004");
        Invoice inv = new Invoice("INV-M", t, LocalDate.of(2026, 12, 14));
        inv.generateInvoice(80.0);
        return inv;
    }

    @Test public void paymentCallsAuthoriseThenExecuteOnTheBoundProcessor() {
        LHMSystem sys = newSystem();
        Invoice inv = newInvoice(sys);
        MockProcessor mock = new MockProcessor(true);
        ClientPayment p = new ClientPayment("P1", data.clients.get(0), 80.0, inv, mock, LocalDate.of(2026, 12, 14));
        inv.addPayment(p);
        assertTrue(p.processPayment());
        assertEquals(Arrays.asList("authorise", "execute"), mock.calls);
    }
    @Test public void declinedPaymentNeverExecutes_andRetriesThreeTimes() {
        LHMSystem sys = newSystem();
        Invoice inv = newInvoice(sys);
        MockProcessor mock = new MockProcessor(false);
        ClientPayment p = new ClientPayment("P2", data.clients.get(0), 80.0, inv, mock, LocalDate.of(2026, 12, 14));
        inv.addPayment(p);
        assertFalse(p.processPayment());
        assertEquals(Arrays.asList("authorise", "authorise", "authorise"), mock.calls);
        assertFalse(mock.calls.contains("execute"));
    }
    @Test public void processorCanBeSwappedAtRunTime() {
        LHMSystem sys = newSystem();
        Invoice inv = newInvoice(sys);
        MockProcessor declined = new MockProcessor(false), approved = new MockProcessor(true);
        ClientPayment p = new ClientPayment("P3", data.clients.get(0), 80.0, inv, declined, LocalDate.of(2026, 12, 14));
        inv.addPayment(p);
        assertFalse(p.processPayment());
        p.setProcessor(approved);
        assertSame(approved, p.getProcessor());
        assertTrue(p.processPayment());
        assertEquals(PaymentStatus.PAID, p.getStatus());
    }
    @Test public void bothRefinedAbstractionsShareOneProcessorInterface() {
        PaymentProcessor card = new CardProcessor();
        assertTrue(card.authorise(10, "r"));
        TxResult r = card.execute(10);
        assertTrue(r.isSuccess());
        assertTrue(card.refund(r.getTxnId()));
        assertFalse(card.refund(r.getTxnId()));          // cannot refund the same transaction twice
        assertNotEquals(new CardProcessor().getProcessorName(), new BankTransferProcessor().getProcessorName());
    }
    @Test public void processorRejectsNonPositiveAmount_BR07() {
        final PaymentProcessor bank = new BankTransferProcessor();
        assertViolation("BR-07", "pre", new Runnable() { public void run() { bank.authorise(0, "r"); } });
    }
    @Test public void paidPaymentProcessorCannotBeChanged_BR10() {
        LHMSystem sys = newSystem();
        final Payment p = sys.makePayment("T004", PayerType.SELF, PaymentMethod.CARD);
        assertViolation("BR-10", "pre", new Runnable() { public void run() { p.setProcessor(new BankTransferProcessor()); } });
    }
    @Test public void polymorphicPaymentsReturnTheirOwnType() {
        LHMSystem sys = newSystem();
        Payment self = sys.makePayment("T004", PayerType.SELF, PaymentMethod.CARD);
        LHMSystem sys2 = newSystem();
        Payment ins = sys2.makePayment("T001", PayerType.INSURANCE, PaymentMethod.CARD);
        assertEquals(ClientPayment.class, self.getClass());
        assertEquals(InsurancePayment.class, ins.getClass());
    }
}
