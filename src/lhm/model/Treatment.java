package lhm.model;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import lhm.ocl.Ocl;

/**
 * Treatment course, aggregate root of its items (composition).
 * OCL  context Treatment
 *      inv BR-11: self.client <> null                                   -- Treatment 0..* : 1 Client
 *      inv BR-12: self.items->size() >= 1  (checked before costing)     -- Treatment 1 : 1..* TreatmentItem
 *      inv BR-02: self.invoice->size() <= 1                             -- Treatment 1 : 0..1 Invoice
 */
public class Treatment {
    /** Additional fee charged when an existing treatment is restarted (case study). */
    public static final double RESTART_FEE = 50.00;

    private final String treatmentId;
    private final Client client;
    private final LocalDate startDate;
    private LocalDate completionDate;      // null until the course is completed
    private double estimatedCost;
    private double finalCost;
    private boolean restarted;
    private boolean paid;
    private Invoice invoice;
    private final List<TreatmentItem> items = new ArrayList<TreatmentItem>();
    private final List<Practitioner> practitioners = new ArrayList<Practitioner>();

    public Treatment(String treatmentId, Client client, LocalDate startDate) {
        Ocl.inv("BR-11", client != null, "a treatment belongs to exactly one client");
        Ocl.inv("BR-05", treatmentId != null && !treatmentId.trim().isEmpty(), "treatmentId must not be empty");
        this.treatmentId = treatmentId; this.client = client; this.startDate = startDate;
        client.attach(this);
    }
    public String getTreatmentId() { return treatmentId; }
    public Client getClient() { return client; }
    public LocalDate getStartDate() { return startDate; }
    public LocalDate getCompletionDate() { return completionDate; }
    public double getFinalCost() { return finalCost; }
    public double getEstimatedCost() { return estimatedCost; }
    public boolean isRestarted() { return restarted; }
    public boolean isPaid() { return paid; }
    public boolean isCompleted() { return completionDate != null; }
    public Invoice getInvoice() { return invoice; }
    public List<TreatmentItem> getItems() { return Collections.unmodifiableList(items); }
    public List<Practitioner> getPractitioners() { return Collections.unmodifiableList(practitioners); }

    void setInvoice(Invoice invoice) { this.invoice = invoice; }
    public void setRestarted(boolean restarted) { this.restarted = restarted; }

    public void addItem(TreatmentItem item) {
        Ocl.pre("BR-05", item != null, "item must not be null");
        items.add(item);
    }
    public void addPractitioner(Practitioner p) {
        Ocl.pre("BR-05", p != null, "practitioner must not be null");
        practitioners.add(p);
        estimatedCost += p.estimateCost();
    }

    /** Sum of the item costs. OCL: pre BR-12: items->notEmpty();  post: result = items->collect(getCost())->sum() */
    public double calculateTotal() {
        Ocl.pre("BR-12", !items.isEmpty(), "a treatment needs at least one item (multiplicity 1..*)");
        double total = 0;
        for (TreatmentItem item : items) total += item.getCost();   // polymorphic call
        return total;
    }
    /** OCL: post BR-03: result = (if restarted then RESTART_FEE else 0 endif) */
    public double applyRestartFee() { return restarted ? RESTART_FEE : 0.0; }

    /** OCL: post BR-03: result = calculateTotal() + applyRestartFee() */
    public double calculateFinalCost() {
        double result = calculateTotal() + applyRestartFee();
        Ocl.post("BR-03", result >= calculateTotal(), "final cost can never be below the item total");
        return result;
    }
    /** Records completion date and final cost (case study: "recorded at the end of the treatment"). */
    public void setCompletionDate(LocalDate date) {
        Ocl.pre("BR-01", date != null && !date.isBefore(startDate), "completion date must not be before start date");
        this.completionDate = date;
        this.finalCost = calculateFinalCost();
    }
    /** OCL: pre BR-01: isCompleted();  post: paid = true */
    public void markPaid() {
        Ocl.pre("BR-01", isCompleted(), "only a completed treatment can be marked as paid");
        this.paid = true;
        Ocl.post("BR-08", paid, "treatment must be marked paid");
    }
}
