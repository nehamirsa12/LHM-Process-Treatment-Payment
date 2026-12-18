package lhm.payment;

import java.time.LocalDate;
import lhm.model.Client;
import lhm.model.Invoice;
import lhm.ocl.Ocl;

/** Refined abstraction: the client pays personally (full amount, or the excess not covered by insurance). */
public class ClientPayment extends Payment {
    private final Client payer;
    public ClientPayment(String id, Client payer, double amount, Invoice invoice, PaymentProcessor p, LocalDate date) {
        super(id, amount, invoice, p, date);
        Ocl.inv("BR-11", payer != null, "a client payment has a payer");
        this.payer = payer;
    }
    public Client getPayer() { return payer; }
    @Override public boolean processPayment() { return settle(); }
    /** Pays the excess. OCL: pre: amount = self.amount */
    public boolean payExcess(double excess) {
        Ocl.pre("BR-06", Math.abs(excess - getAmount()) < 0.005, "excess must equal this payment's amount");
        return processPayment();
    }
}
