package lhm.service;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import lhm.model.*;
import lhm.ocl.Ocl;
import lhm.ocl.OclViolationException;
import lhm.payment.*;

/**
 * System class (facade) for the use case "Process Treatment Payment" (A1 class diagram and Table 5).
 * Attributes: clients, treatments. Public methods: exactly the eight of Table 5. Private: notifyClient().
 * The processors and the notifier are the required interfaces of the component model (A1 Task 5)
 * and are passed to the constructor so that they can be replaced by test doubles.
 */
public class LHMSystem {
    private final List<Client> clients;
    private final List<Treatment> treatments;
    private final Map<PaymentMethod, PaymentProcessor> processors;
    private final NotificationService notifier;

    public LHMSystem(List<Client> clients, List<Treatment> treatments,
                     Map<PaymentMethod, PaymentProcessor> processors, NotificationService notifier) {
        Ocl.pre("BR-11", clients != null && treatments != null, "clients and treatments are required");
        Ocl.pre("BR-10", processors != null && processors.containsKey(PaymentMethod.CARD)
                && processors.containsKey(PaymentMethod.BANK_TRANSFER)
                && processors.containsKey(PaymentMethod.INSURER_CLAIM), "all three processors are required");
        this.clients = new ArrayList<Client>(clients);
        this.treatments = new ArrayList<Treatment>(treatments);
        this.processors = new EnumMap<PaymentMethod, PaymentProcessor>(processors);
        this.notifier = notifier;
    }
    public LHMSystem(List<Client> clients, List<Treatment> treatments) {
        this(clients, treatments, defaultProcessors(), new ConsoleNotifier());
    }
    public static Map<PaymentMethod, PaymentProcessor> defaultProcessors() {
        return processors(new CardProcessor(), new BankTransferProcessor(), new InsurerClaimProcessor());
    }
    public static Map<PaymentMethod, PaymentProcessor> processors(PaymentProcessor card, PaymentProcessor bank, PaymentProcessor claim) {
        Map<PaymentMethod, PaymentProcessor> m = new EnumMap<PaymentMethod, PaymentProcessor>(PaymentMethod.class);
        m.put(PaymentMethod.CARD, card);
        m.put(PaymentMethod.BANK_TRANSFER, bank);
        m.put(PaymentMethod.INSURER_CLAIM, claim);
        return m;
    }

    // ---------- the eight public methods of A1 Table 5 ----------

    /** OCL: pre: treatmentId <> null;  post: result <> null (otherwise BR-01 is violated) */
    public Treatment findTreatment(String treatmentId) {
        Ocl.pre("BR-01", treatmentId != null, "treatmentId must not be null");
        for (Treatment t : treatments) if (t.getTreatmentId().equals(treatmentId)) return t;
        throw new OclViolationException("BR-01", "post", "treatment " + treatmentId + " does not exist");
    }

    /** OCL: pre BR-01: findTreatment(id).isCompleted();  post BR-03: result = items sum + restart fee */
    public double calculateFinalCost(String treatmentId) {
        Treatment t = findTreatment(treatmentId);
        Ocl.pre("BR-01", t.isCompleted(), "treatment must be completed before payment");
        return t.calculateFinalCost();
    }

    /** OCL: result = policy exists and policy.isValid(today) and insurer.verifyPolicy(no).covered */
    public boolean verifyInsurance(String clientId, String policyNo) {
        for (Client c : clients) {
            if (!c.getClientId().equals(clientId)) continue;
            for (InsurancePolicy p : c.getPolicies())
                if (p.getPolicyNo().equals(policyNo))
                    return p.isValid(LocalDate.now()) && p.getInsurer().verifyPolicy(policyNo).isCovered();
        }
        return false;
    }

    /**
     * Runs the whole use case (steps 4-11). The insurance policy is the first valid, covered policy of the client.
     * OCL  context LHMSystem::makePayment(treatmentId: String, payer: PayerType, method: PaymentMethod): Payment
     *      pre BR01: findTreatment(treatmentId).isCompleted()
     *      pre BR08: not findTreatment(treatmentId).isPaid()
     *      pre BR10: method = CARD or method = BANK_TRANSFER
     *      pre BR09: invoice->isEmpty() or invoice has no PENDING or PAID payment
     *      post BR10: result.status = 'PAID' or result.status = 'FAILED'
     */
    public Payment makePayment(String treatmentId, PayerType payer, PaymentMethod method) {
        Ocl.pre("BR-10", payer != null && method != null, "payer and method are required");
        Ocl.pre("BR-10", method == PaymentMethod.CARD || method == PaymentMethod.BANK_TRANSFER,
                "the client chooses card or bank transfer");
        Treatment t = findTreatment(treatmentId);
        Ocl.pre("BR-01", t.isCompleted(), "treatment must be completed before payment");
        Ocl.pre("BR-08", !t.isPaid(), "treatment is already paid");
        Invoice inv = t.getInvoice();
        Ocl.pre("BR-09", inv == null || !hasActivePayments(inv), "invoice already has active payments");

        double cost = calculateFinalCost(treatmentId);
        if (inv == null) inv = new Invoice("INV-" + String.format("%04d", countInvoices() + 1), t, LocalDate.now());
        inv.generateInvoice(cost);
        inv.setSurcharge(0);

        Payment result = null;
        InsurancePolicy policy = null;
        if (payer == PayerType.INSURANCE) {
            policy = firstUsablePolicy(t.getClient());
            if (policy == null) {                                    // alternative flow E2
                send(t.getClient(), "Insurance policy not valid; you will pay personally.");
            }
        }
        if (policy != null) {
            inv.setSurcharge(policy.calculateSurcharge(t.getItems()));      // extension: surcharge
            double payable = inv.getTotal();
            double insured = Math.min(policy.getCoverLimit(), payable);
            double excess = payable - insured;
            if (insured > Invoice.EPSILON) {
                InsurancePayment ip = new InsurancePayment(nextPaymentId(), policy, insured, excess, inv,
                        processors.get(PaymentMethod.INSURER_CLAIM), LocalDate.now());
                inv.addPayment(ip);
                ClientPayment excessPayment = null;
                if (excess > Invoice.EPSILON) {
                    excessPayment = new ClientPayment(nextPaymentId(), t.getClient(), excess, inv,
                            processors.get(method), LocalDate.now());
                    inv.addPayment(excessPayment);                    // stays PENDING until the claim is paid
                }
                ip.processPayment();
                notifyClient(ip.getPaymentId());
                if (PaymentStatus.PAID.equals(ip.getStatus()) && excessPayment != null) {
                    excessPayment.processPayment();
                    notifyClient(excessPayment.getPaymentId());
                }
                result = ip;
            }
        }
        if (result == null) {                                        // self-pay (or fallback)
            ClientPayment cp = new ClientPayment(nextPaymentId(), t.getClient(), inv.getTotal(), inv,
                    processors.get(method), LocalDate.now());
            inv.addPayment(cp);
            cp.processPayment();
            notifyClient(cp.getPaymentId());
            result = cp;
        }
        Ocl.post("BR-10", PaymentStatus.PAID.equals(result.getStatus()) || PaymentStatus.FAILED.equals(result.getStatus()),
                "payment must end PAID or FAILED");
        return result;
    }

    /**
     * Retries a FAILED payment with its current processor. To change channel, the caller first calls
     * payment.setProcessor(...) (the Bridge) and then retryPayment (exception flow E5).
     * OCL: pre BR-10: payment.status = 'FAILED'
     */
    public boolean retryPayment(String paymentId) {
        Payment p = getPayment(paymentId);
        Ocl.pre("BR-10", PaymentStatus.FAILED.equals(p.getStatus()), "only a failed payment can be retried");
        boolean ok = p.processPayment();
        notifyClient(p.getPaymentId());
        if (ok && p instanceof InsurancePayment) {                  // the client excess was waiting for the claim
            for (Payment sibling : p.getInvoice().getPayments()) {
                if (sibling instanceof ClientPayment && PaymentStatus.PENDING.equals(sibling.getStatus())) {
                    sibling.processPayment();
                    notifyClient(sibling.getPaymentId());
                }
            }
        }
        return ok;
    }

    /** OCL: post: result = payments->any(p | p.paymentId = paymentId).status */
    public String getPaymentStatus(String paymentId) { return getPayment(paymentId).getStatus(); }

    /** OCL: pre BR-10: payment.status = 'PAID' */
    public String issueReceipt(String paymentId) { return getPayment(paymentId).generateReceipt(); }

    /** OCL: pre BR-10: status <> 'PAID'; post: status = 'CANCELLED' and invoice.isPaid = false */
    public boolean cancelPayment(String paymentId) {
        Payment p = getPayment(paymentId);
        p.cancel();
        if (p instanceof InsurancePayment) {                        // waiting excess payments are cancelled with it
            for (Payment sibling : p.getInvoice().getPayments())
                if (PaymentStatus.PENDING.equals(sibling.getStatus())) sibling.cancel();
        }
        return PaymentStatus.CANCELLED.equals(p.getStatus());
    }

    // ---------- private helpers (notifyClient is in the A1 class diagram) ----------

    /** Tells the client the result of a payment (A1: -notifyClient(pId): void). */
    private void notifyClient(String paymentId) {
        Payment p = getPayment(paymentId);
        Client c = p.getInvoice().getTreatment().getClient();
        if (PaymentStatus.PAID.equals(p.getStatus()))
            send(c, "Payment " + paymentId + " of " + String.format("%.2f", p.getAmount()) + " received.");
        else
            send(c, "Payment " + paymentId + " FAILED after " + p.getAttempts() + " attempts.");
    }
    private void send(Client c, String message) { notifier.sendNotification(c.getEmail(), message); }

    private Payment getPayment(String paymentId) {
        for (Treatment t : treatments) {
            if (t.getInvoice() == null) continue;
            for (Payment p : t.getInvoice().getPayments()) if (p.getPaymentId().equals(paymentId)) return p;
        }
        throw new OclViolationException("BR-10", "pre", "unknown payment " + paymentId);
    }
    private InsurancePolicy firstUsablePolicy(Client c) {
        for (InsurancePolicy p : c.getPolicies())
            if (p.isValid(LocalDate.now()) && p.getInsurer().verifyPolicy(p.getPolicyNo()).isCovered()) return p;
        return null;
    }
    private boolean hasActivePayments(Invoice inv) {
        for (Payment p : inv.getPayments())
            if (PaymentStatus.PAID.equals(p.getStatus()) || PaymentStatus.PENDING.equals(p.getStatus())) return true;
        return false;
    }
    private int countInvoices() {
        int n = 0;
        for (Treatment t : treatments) if (t.getInvoice() != null) n++;
        return n;
    }
    private String nextPaymentId() {
        int n = 0;
        for (Treatment t : treatments) if (t.getInvoice() != null) n += t.getInvoice().getPayments().size();
        return "PAY-" + String.format("%04d", n + 1);
    }
}
