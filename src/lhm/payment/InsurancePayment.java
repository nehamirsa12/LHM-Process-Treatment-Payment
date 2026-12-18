package lhm.payment;

import java.time.LocalDate;
import lhm.model.InsurancePolicy;
import lhm.model.Invoice;
import lhm.ocl.Ocl;

/**
 * Refined abstraction: the insured portion, claimed from the insurer.
 * OCL  context InsurancePayment
 *      inv BR-06: self.insuredAmount <= self.policy.coverLimit
 *      inv BR-06: self.insuredAmount + self.excess = self.invoice.getTotal()
 */
public class InsurancePayment extends Payment {
    private final InsurancePolicy policy;
    private final double excess;

    public InsurancePayment(String id, InsurancePolicy policy, double insuredAmount, double excess,
                            Invoice invoice, PaymentProcessor p, LocalDate date) {
        super(id, insuredAmount, invoice, p, date);
        Ocl.inv("BR-06", policy != null, "an insurance payment claims against exactly one policy");
        Ocl.inv("BR-06", insuredAmount <= policy.getCoverLimit() + 0.005, "insured amount exceeds cover limit");
        Ocl.inv("BR-06", Math.abs(insuredAmount + excess - invoice.getTotal()) < 0.005,
                "insured amount + excess must equal the invoice total");
        this.policy = policy; this.excess = excess;
    }
    public InsurancePolicy getPolicy() { return policy; }
    public double getInsuredAmount() { return getAmount(); }
    public double getExcess() { return excess; }

    /** Surcharge applied to this invoice (calculated by the policy, stored on the invoice). */
    public double applySurcharge() { return getInvoice().getSurcharge(); }

    /** OCL: pre BR-06: policy.isValid(paymentDate) */
    @Override public boolean processPayment() {
        Ocl.pre("BR-06", policy.isValid(getPaymentDate()), "policy is not valid on the payment date");
        return settle();
    }
    /** Claim is sent after the transaction executes; a rejected claim fails the payment. */
    @Override protected boolean afterExecute() { return submitClaim(); }

    public boolean submitClaim() { return policy.getInsurer().submitClaim(getAmount()); }
}
