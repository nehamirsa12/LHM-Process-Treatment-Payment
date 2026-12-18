package lhm.model;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import lhm.ocl.Ocl;

/**
 * Patient of LHM.
 * OCL  context Client
 *      inv BR-11: self.treatments->forAll(t | t.client = self)      -- Client 1 : 0..* Treatment
 *      inv BR-11: self.policies->forAll(p | p.client = self)        -- Client 1 : 0..* InsurancePolicy
 */
public class Client {
    private final String clientId;
    private final String fullName;
    private final LocalDate dateOfBirth;
    private final String email;
    private final List<InsurancePolicy> policies = new ArrayList<InsurancePolicy>();
    private final List<Treatment> treatments = new ArrayList<Treatment>();

    public Client(String clientId, String fullName, LocalDate dateOfBirth, String email) {
        Ocl.inv("BR-05", clientId != null && !clientId.trim().isEmpty(), "clientId must not be empty");
        Ocl.inv("BR-05", fullName != null && !fullName.trim().isEmpty(), "fullName must not be empty");
        this.clientId = clientId; this.fullName = fullName;
        this.dateOfBirth = dateOfBirth; this.email = email;
    }
    public String getClientId() { return clientId; }
    public String getFullName() { return fullName; }
    public LocalDate getDateOfBirth() { return dateOfBirth; }
    public String getEmail() { return email; }
    public List<InsurancePolicy> getPolicies() { return Collections.unmodifiableList(policies); }
    public List<Treatment> getTreatments() { return Collections.unmodifiableList(treatments); }

    void attach(InsurancePolicy p) { policies.add(p); }
    void attach(Treatment t) { treatments.add(t); }
}
