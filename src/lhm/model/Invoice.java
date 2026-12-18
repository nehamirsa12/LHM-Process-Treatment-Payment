package lhm.model;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import lhm.ocl.Ocl;
import lhm.payment.Payment;

/**
 * Itemised bill of one treatment.
 * OCL  context Invoice
 *      inv BR-09: self.payments->select(p | p.status = PAID)->collect(amount)->sum() <= self.getTotal() + 0.005
 *      inv BR-09: self.paid implies self.isSettled()
 */
public class Invoice {
    /** Tolerance for comparing money held as double. */
    public static final double EPSILON = 0.005;

    private final String invoiceNo;
    private final LocalDate issueDate;
    private final Treatment treatment;
    private double totalAmount;
    private double surcharge;
    private boolean paid;
    private final List<Payment> payments = new ArrayList<Payment>();

    public Invoice(String invoiceNo, Treatment treatment, LocalDate issueDate) {
        Ocl.pre("BR-02", treatment != null && treatment.isCompleted(), "an invoice needs a completed treatment");
        this.invoiceNo = invoiceNo; this.treatment = treatment; this.issueDate = issueDate;
        treatment.setInvoice(this);
    }
    public String getInvoiceNo() { return invoiceNo; }
    public LocalDate getIssueDate() { return issueDate; }
    public Treatment getTreatment() { return treatment; }
    public double getSurcharge() { return surcharge; }
    public boolean isPaid() { return paid; }
    public List<Payment> getPayments() { return Collections.unmodifiableList(payments); }

    /** OCL: pre: totalCost >= 0;  post: totalAmount = totalCost */
    public void generateInvoice(double totalCost) {
        Ocl.pre("BR-02", totalCost >= 0, "invoice total must not be negative");
        this.totalAmount = totalCost;
        Ocl.post("BR-02", totalAmount == totalCost, "invoice total must equal the final cost");
    }
    public void setSurcharge(double surcharge) {
        Ocl.pre("BR-04", surcharge >= 0, "surcharge must not be negative");
        this.surcharge = surcharge;
    }
    /** Amount the invoice asks for: final cost plus any insurance surcharge. */
    public double getTotal() { return totalAmount + surcharge; }

    private double paidAmount() {
        double sum = 0;
        for (Payment p : payments) if (PaymentStatus.PAID.equals(p.getStatus())) sum += p.getAmount();
        return sum;
    }
    private double committedAmount() {
        double sum = 0;
        for (Payment p : payments)
            if (PaymentStatus.PAID.equals(p.getStatus()) || PaymentStatus.PENDING.equals(p.getStatus())) sum += p.getAmount();
        return sum;
    }

    /** OCL: post: result = (paidAmount() >= getTotal() - 0.005 and getTotal() > 0) */
    public boolean isSettled() {
        return getTotal() > 0 && paidAmount() >= getTotal() - EPSILON;
    }
    /**
     * OCL  pre  BR-09: not paid and committedAmount() + p.amount <= getTotal() + 0.005 (no over-payment)
     *      post BR-09: self.payments->size() = self.payments@pre->size() + 1
     */
    public void addPayment(Payment p) {
        Ocl.pre("BR-09", !paid, "invoice is already paid");
        Ocl.pre("BR-09", committedAmount() + p.getAmount() <= getTotal() + EPSILON,
                "payments would exceed the invoice total");
        int sizeAtPre = payments.size();                      // value of payments@pre
        payments.add(p);
        Ocl.post("BR-09", payments.size() == sizeAtPre + 1, "exactly one payment must be added");
    }
    /** OCL: pre BR-09: isSettled() and not paid;  post: paid = true and treatment.paid = true */
    public void markPaid() {
        Ocl.pre("BR-09", !paid, "invoice is already paid");
        Ocl.pre("BR-09", isSettled(), "invoice can only be closed when fully settled");
        paid = true;
        treatment.markPaid();
        Ocl.post("BR-09", paid && treatment.isPaid(), "invoice and treatment must both be paid");
    }
}
