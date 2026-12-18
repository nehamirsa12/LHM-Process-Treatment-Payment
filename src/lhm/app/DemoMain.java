package lhm.app;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import lhm.model.*;
import lhm.ocl.OclViolationException;
import lhm.payment.*;
import lhm.service.*;

/** Console demo of the Process Treatment Payment use case with seed data. */
public class DemoMain {

    /** Seed data: clients, treatments and the insurer, so that tests can reach them. */
    public static class Data {
        public final List<Client> clients = new ArrayList<Client>();
        public final List<Treatment> treatments = new ArrayList<Treatment>();
        public Insurer insurer;
    }

    public static void main(String[] args) {
        System.out.println("=== Scenario A: client pays by card, no exceptions (T001) ===");
        LHMSystem sys = newSystem(new CardProcessor(), new BankTransferProcessor());
        Payment a = sys.makePayment("T001", PayerType.SELF, PaymentMethod.CARD);
        System.out.println("   status=" + a.getStatus() + " amount=" + a.getAmount() + " attempts=" + a.getAttempts());
        System.out.println("   " + sys.issueReceipt(a.getPaymentId()));

        System.out.println("\n=== Scenario B: insured client, 10% surcharge, cover limit 1000 (T001) ===");
        sys = newSystem(new CardProcessor(), new BankTransferProcessor());
        Payment b = sys.makePayment("T001", PayerType.INSURANCE, PaymentMethod.CARD);
        Invoice inv = b.getInvoice();
        System.out.println("   final cost=" + sys.calculateFinalCost("T001") + " surcharge=" + inv.getSurcharge() + " invoice total=" + inv.getTotal());
        for (Payment p : inv.getPayments())
            System.out.println("   " + p.getPaymentId() + " " + p.getClass().getSimpleName() + " amount=" + p.getAmount() + " " + p.getStatus());
        System.out.println("   invoice paid=" + inv.isPaid() + ", treatment paid=" + inv.getTreatment().isPaid());

        System.out.println("\n=== Scenario C: restarted treatment with other-hospital service (T002) ===");
        sys = newSystem(new CardProcessor(), new BankTransferProcessor());
        System.out.println("   final cost = " + sys.calculateFinalCost("T002") + " (items 440.00 + restart fee 50.00)");

        System.out.println("\n=== Scenario D: expired policy falls back to self-pay (T005, client C002) ===");
        sys = newSystem(new CardProcessor(), new BankTransferProcessor());
        Payment d = sys.makePayment("T005", PayerType.INSURANCE, PaymentMethod.BANK_TRANSFER);
        System.out.println("   " + d.getClass().getSimpleName() + " amount=" + d.getAmount() + " " + d.getStatus());

        System.out.println("\n=== Scenario E: card declined twice, approved on 3rd attempt (T004) ===");
        sys = newSystem(new CardProcessor(2), new BankTransferProcessor());
        Payment e = sys.makePayment("T004", PayerType.SELF, PaymentMethod.CARD);
        System.out.println("   status=" + e.getStatus() + " attempts=" + e.getAttempts());

        System.out.println("\n=== Scenario F: card declined 3 times -> FAILED, retry by bank transfer (T004) ===");
        sys = newSystem(new CardProcessor(3), new BankTransferProcessor());
        Payment f = sys.makePayment("T004", PayerType.SELF, PaymentMethod.CARD);
        System.out.println("   status=" + f.getStatus() + " attempts=" + f.getAttempts());
        f.setProcessor(new BankTransferProcessor());                 // change channel through the Bridge
        boolean retried = sys.retryPayment(f.getPaymentId());
        System.out.println("   retry via BankTransferProcessor success=" + retried + " status=" + sys.getPaymentStatus(f.getPaymentId()));

        System.out.println("\n=== Scenario G: OCL constraints rejecting invalid requests ===");
        sys = newSystem(new CardProcessor(), new BankTransferProcessor());
        try { sys.makePayment("T003", PayerType.SELF, PaymentMethod.CARD); }
        catch (OclViolationException ex) { System.out.println("   T003 (not completed): " + ex.getMessage()); }
        try { sys.makePayment("T004", PayerType.SELF, PaymentMethod.INSURER_CLAIM); }
        catch (OclViolationException ex) { System.out.println("   INSURER_CLAIM chosen by client: " + ex.getMessage()); }
        Payment g = sys.makePayment("T004", PayerType.SELF, PaymentMethod.CARD);
        try { sys.makePayment("T004", PayerType.SELF, PaymentMethod.CARD); }
        catch (OclViolationException ex) { System.out.println("   paying twice: " + ex.getMessage()); }
        try { sys.cancelPayment(g.getPaymentId()); }
        catch (OclViolationException ex) { System.out.println("   cancelling a PAID payment: " + ex.getMessage()); }
    }

    /** Builds a system with fresh seed data and the given card and bank processors. */
    public static LHMSystem newSystem(PaymentProcessor card, PaymentProcessor bank) {
        Data d = buildSeed();
        return new LHMSystem(d.clients, d.treatments,
                LHMSystem.processors(card, bank, new InsurerClaimProcessor()), new ConsoleNotifier());
    }

    /**
     * Seed data (dates are relative to today so that policy validity is always as described):
     * C001 has policies P-100 (valid, 10% surcharge, cover 1000) and P-OLD (expired); treatments T001-T004.
     * C002 only has an expired policy (T005). C003 has no policy (T006).
     */
    public static Data buildSeed() {
        Data d = new Data();
        LocalDate today = LocalDate.now();
        Insurer ins = new Insurer("I01", "SafeLife", "https://api.safelife.example");
        ins.register("P-100", 1000.0);
        ins.register("P-OLD", 1000.0);
        ins.register("P-EXP", 1000.0);
        d.insurer = ins;

        Client c1 = new Client("C001", "Sara Ahmed", LocalDate.of(1990, 5, 17), "sara@example.com");
        new InsurancePolicy("P-100", c1, ins, today.minusMonths(6), today.plusMonths(6), 1000.0, 0.10);
        new InsurancePolicy("P-OLD", c1, ins, today.minusYears(3), today.minusYears(1), 1000.0, 0.10);
        Client c2 = new Client("C002", "Omar Khan", LocalDate.of(1985, 3, 2), "omar@example.com");
        new InsurancePolicy("P-EXP", c2, ins, today.minusYears(3), today.minusYears(1), 1000.0, 0.10);
        Client c3 = new Client("C003", "Lena Brown", LocalDate.of(1978, 9, 30), "lena@example.com");
        Practitioner dr = new Practitioner("D01", "Dr Hall", "Surgeon");

        Treatment t1 = new Treatment("T001", c1, today.minusDays(40));
        t1.addPractitioner(dr);
        t1.addItem(new Operation("I1", "Knee arthroscopy", "SURGERY", 1200.00));
        t1.addItem(new Consultation("I2", "Follow-up consultation (45 min)", 45, 80.00));
        t1.addItem(new Medicine("I3", "Painkillers", 4, 7.50));
        t1.setCompletionDate(today.minusDays(5));

        Treatment t2 = new Treatment("T002", c1, today.minusDays(60));
        t2.setRestarted(true);
        t2.addItem(new Consultation("I4", "Consultation (30 min)", 30, 80.00));
        t2.addItem(new Prescription("I5", "Repeat prescription x3", 3, 20.00));
        t2.addItem(new Operation("I6", "MRI scan at City Hospital", "OTHER_HOSPITAL", 300.00));   // other-hospital charge
        t2.setCompletionDate(today.minusDays(10));

        Treatment t3 = new Treatment("T003", c1, today.minusDays(3));                // still in progress
        t3.addItem(new Consultation("I7", "Consultation", 30, 80.00));

        Treatment t4 = new Treatment("T004", c1, today.minusDays(8));
        t4.addItem(new Consultation("I8", "Check-up (30 min)", 30, 80.00));
        t4.setCompletionDate(today.minusDays(7));

        Treatment t5 = new Treatment("T005", c2, today.minusDays(8));
        t5.addItem(new Consultation("I9", "Check-up (30 min)", 30, 80.00));
        t5.setCompletionDate(today.minusDays(7));

        Treatment t6 = new Treatment("T006", c3, today.minusDays(8));
        t6.addItem(new Consultation("I10", "Check-up (30 min)", 30, 80.00));
        t6.setCompletionDate(today.minusDays(7));

        d.clients.add(c1); d.clients.add(c2); d.clients.add(c3);
        d.treatments.add(t1); d.treatments.add(t2); d.treatments.add(t3);
        d.treatments.add(t4); d.treatments.add(t5); d.treatments.add(t6);
        return d;
    }
}
