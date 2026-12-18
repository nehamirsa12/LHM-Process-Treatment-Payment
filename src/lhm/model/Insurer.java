package lhm.model;

import java.util.HashMap;
import java.util.Map;
import lhm.ocl.Ocl;

/** External insurance company (simulated). Verifies policies and accepts claims. */
public class Insurer {
    private final String insurerId;
    private final String name;
    private final String apiEndpoint;
    private final Map<String, Double> registeredPolicies = new HashMap<String, Double>();
    private double claimsTotal;
    private boolean acceptingClaims = true;

    public Insurer(String insurerId, String name, String apiEndpoint) {
        this.insurerId = insurerId; this.name = name; this.apiEndpoint = apiEndpoint;
    }
    public String getInsurerId() { return insurerId; }
    public String getName() { return name; }
    public String getApiEndpoint() { return apiEndpoint; }
    public void register(String policyNo, double coverLimit) { registeredPolicies.put(policyNo, coverLimit); }
    public void setAcceptingClaims(boolean accepting) { this.acceptingClaims = accepting; }
    public double getClaimsTotal() { return claimsTotal; }

    /** OCL: post: result.covered = registeredPolicies->includesKey(policyNo) */
    public Coverage verifyPolicy(String policyNo) {
        Double limit = registeredPolicies.get(policyNo);
        return limit == null ? new Coverage(false, 0) : new Coverage(true, limit);
    }
    /** OCL: pre BR-06: amount > 0 */
    public boolean submitClaim(double amount) {
        Ocl.pre("BR-06", amount > 0, "a claim must be for a positive amount");
        if (!acceptingClaims) return false;
        claimsTotal += amount;
        return true;
    }
}
