package lhm.model;

import java.time.LocalDate;
import java.util.List;
import lhm.ocl.Ocl;

/**
 * Insurance policy held by a client and issued by one insurer.
 * OCL  context InsurancePolicy
 *      inv BR-04: self.surchargeRate >= 0 and self.surchargeRate <= 1
 *      inv BR-04: self.coverLimit >= 0 and self.validFrom <= self.validTo
 */
public class InsurancePolicy {
    private final String policyNo;
    private final LocalDate validFrom;
    private final LocalDate validTo;
    private final double coverLimit;
    private final double surchargeRate;
    private final Insurer insurer;
    private final Client client;

    public InsurancePolicy(String policyNo, Client client, Insurer insurer, LocalDate validFrom,
                           LocalDate validTo, double coverLimit, double surchargeRate) {
        Ocl.inv("BR-04", surchargeRate >= 0 && surchargeRate <= 1, "surchargeRate must be between 0 and 1");
        Ocl.inv("BR-04", coverLimit >= 0, "coverLimit must not be negative");
        Ocl.inv("BR-04", validFrom != null && validTo != null && !validFrom.isAfter(validTo), "validFrom must not be after validTo");
        Ocl.inv("BR-11", client != null && insurer != null, "a policy belongs to one client and one insurer");
        this.policyNo = policyNo; this.client = client; this.insurer = insurer;
        this.validFrom = validFrom; this.validTo = validTo;
        this.coverLimit = coverLimit; this.surchargeRate = surchargeRate;
        client.attach(this);
    }
    public String getPolicyNo() { return policyNo; }
    public Insurer getInsurer() { return insurer; }
    public Client getClient() { return client; }
    public double getCoverLimit() { return coverLimit; }
    public double getSurchargeRate() { return surchargeRate; }

    /** OCL: post: result = (date >= validFrom and date <= validTo) */
    public boolean isValid(LocalDate date) {
        return !date.isBefore(validFrom) && !date.isAfter(validTo);
    }
    /** OCL: pre BR-04: items->notEmpty();  post BR-04: result = items->collect(i | i.getCost())->sum() * self.surchargeRate */
    public double calculateSurcharge(List<TreatmentItem> items) {
        Ocl.pre("BR-04", items != null, "items must not be null");
        double cost = 0;
        for (TreatmentItem item : items) cost += item.getCost();
        return cost * surchargeRate;
    }
}
