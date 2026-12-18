package lhm.payment;

import java.time.LocalDate;
import lhm.model.Invoice;
import lhm.model.PaymentStatus;
import lhm.ocl.Ocl;

/**
 * Abstraction of the Bridge pattern: WHAT is paid. HOW it is executed is delegated to a PaymentProcessor.
 * OCL  context Payment
 *      inv BR-07: self.amount > 0
 *      inv BR-07: self.attempts <= 3
 *      inv BR-10: self.status = 'PAID' implies self.processor <> null
 */
public abstract class Payment {
    /** Authorisation attempts per round (sequence diagram guard [attempts < 3 and not authorised]). */
    public static final int MAX_AUTH_ATTEMPTS = 3;

    private final String paymentId;
    private final double amount;
    private final LocalDate paymentDate;
    private final Invoice invoice;                       // association Invoice 1 - 1..* Payment
    private String status = PaymentStatus.PENDING;
    protected PaymentProcessor processor;                // the "bridge"
    private int attempts;                                // loop counter of the authorisation loop

    protected Payment(String paymentId, double amount, Invoice invoice, PaymentProcessor processor, LocalDate date) {
        Ocl.inv("BR-07", amount > 0, "payment amount must be positive");
        Ocl.inv("BR-10", processor != null, "a payment needs a processor");
        Ocl.inv("BR-09", invoice != null, "a payment settles exactly one invoice");
        this.paymentId = paymentId; this.amount = amount; this.invoice = invoice;
        this.processor = processor; this.paymentDate = date;
    }
    public String getPaymentId() { return paymentId; }
    public double getAmount() { return amount; }
    public LocalDate getPaymentDate() { return paymentDate; }
    public Invoice getInvoice() { return invoice; }
    public PaymentProcessor getProcessor() { return processor; }
    public int getAttempts() { return attempts; }
    /** Returns PENDING, PAID, FAILED or CANCELLED (A1: getStatus(): String). */
    public String getStatus() { return status; }

    /** Each refined abstraction decides its own payer-specific logic. */
    public abstract boolean processPayment();

    /** OCL: pre BR-10: p <> null and status <> 'PAID';  post: self.processor = p */
    public void setProcessor(PaymentProcessor p) {
        Ocl.pre("BR-10", p != null, "processor must not be null");
        Ocl.pre("BR-10", !PaymentStatus.PAID.equals(status), "cannot change the processor of a paid payment");
        this.processor = p;
        Ocl.post("BR-10", this.processor == p, "processor must be replaced");
    }
    /** Hook for refined abstractions (template method). Return false to fail the payment. */
    protected boolean afterExecute() { return true; }

    /**
     * Shared authorise-then-execute algorithm with up to three attempts.
     * OCL  pre  BR-10: status = 'PENDING' or status = 'FAILED'
     *      post BR-07: attempts <= 3
     *      post BR-10: status = 'PAID' or status = 'FAILED'
     */
    protected boolean settle() {
        Ocl.pre("BR-10", PaymentStatus.PENDING.equals(status) || PaymentStatus.FAILED.equals(status),
                "only a pending or failed payment can be processed (status is " + status + ")");
        attempts = 0;
        boolean authorised = false;
        while (attempts < MAX_AUTH_ATTEMPTS && !authorised) {   // loop fragment in the sequence diagram
            attempts++;
            authorised = processor.authorise(amount, paymentId);
        }
        boolean ok = false;
        if (authorised) {
            TxResult result = processor.execute(amount);
            ok = result.isSuccess() && afterExecute();
        }
        status = ok ? PaymentStatus.PAID : PaymentStatus.FAILED;
        Ocl.post("BR-07", attempts <= MAX_AUTH_ATTEMPTS, "at most three attempts per round");
        Ocl.post("BR-10", PaymentStatus.PAID.equals(status) || PaymentStatus.FAILED.equals(status), "illegal end state");
        if (ok && invoice.isSettled()) invoice.markPaid();                 // message 9.3 in the sequence diagram
        return ok;
    }
    /** Used by LHMSystem.cancelPayment(). OCL: pre BR-10: status <> 'PAID';  post: status = 'CANCELLED' */
    public void cancel() {
        Ocl.pre("BR-10", !PaymentStatus.PAID.equals(status), "a paid payment cannot be cancelled");
        status = PaymentStatus.CANCELLED;
    }
    /** OCL: pre BR-10: status = 'PAID' */
    public String generateReceipt() {
        Ocl.pre("BR-10", PaymentStatus.PAID.equals(status), "a receipt is only issued for a paid payment");
        return String.format("RECEIPT %s | invoice %s | amount %.2f | via %s | %s",
                paymentId, invoice.getInvoiceNo(), amount, processor.getProcessorName(), paymentDate);
    }
}
