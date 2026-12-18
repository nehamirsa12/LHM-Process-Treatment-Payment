package lhm;

import lhm.app.DemoMain;
import lhm.model.Invoice;
import lhm.model.PaymentStatus;
import lhm.ocl.OclViolationException;
import lhm.payment.*;
import lhm.service.*;
import static org.junit.Assert.*;

/** Shared seed data and helpers. Seed: see DemoMain.buildSeed() (clients C001-C003, policies, treatments T001-T006). */
public abstract class TestBase {
    protected static final double DELTA = 0.005;
    protected InMemoryNotifier notifier;
    protected DemoMain.Data data;

    protected LHMSystem newSystem(PaymentProcessor card, PaymentProcessor bank) {
        notifier = new InMemoryNotifier();
        data = DemoMain.buildSeed();
        return new LHMSystem(data.clients, data.treatments,
                LHMSystem.processors(card, bank, new InsurerClaimProcessor()), notifier);
    }
    protected LHMSystem newSystem() { return newSystem(new CardProcessor(), new BankTransferProcessor()); }

    /** Sum of the PAID payments of an invoice. */
    protected static double paidAmount(Invoice inv) {
        double sum = 0;
        for (Payment p : inv.getPayments()) if (PaymentStatus.PAID.equals(p.getStatus())) sum += p.getAmount();
        return sum;
    }

    /** Asserts that the code throws an OCL violation of the given rule id and kind (pre/post/inv). */
    protected static void assertViolation(String rule, String kind, Runnable action) {
        try {
            action.run();
            fail("expected OCL violation " + rule + " " + kind);
        } catch (OclViolationException e) {
            assertEquals(rule, e.getRuleId());
            assertEquals(kind, e.getKind());
        }
    }
}
