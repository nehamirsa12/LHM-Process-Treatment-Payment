package lhm.model;
import lhm.ocl.Ocl;
/** Prescription with repeats. A practitioner may suspend it, after which it costs nothing. */
public class Prescription extends TreatmentItem {
    private final int repeats;
    private boolean suspended;
    public Prescription(String id, String description, int repeats, double pricePerIssue) {
        super(id, description, pricePerIssue);
        Ocl.inv("BR-05", repeats >= 1, "a prescription has at least one issue");
        this.repeats = repeats;
    }
    public int getRepeats() { return repeats; }
    public void suspend() { suspended = true; }
    public boolean isSuspended() { return suspended; }
    @Override public double getCost() { return suspended ? 0.0 : baseCost * repeats; }
}
