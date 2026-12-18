package lhm.model;
import lhm.ocl.Ocl;
/** Consultation: baseCost is the price of one 30-minute block; part blocks are rounded up. */
public class Consultation extends TreatmentItem {
    private static final int BLOCK_MINUTES = 30;
    private final int minutes;
    public Consultation(String id, String description, int minutes, double pricePerBlock) {
        super(id, description, pricePerBlock);
        Ocl.inv("BR-05", minutes > 0, "minutes must be positive");
        this.minutes = minutes;
    }
    public int getMinutes() { return minutes; }
    @Override public double getCost() {
        int blocks = (minutes + BLOCK_MINUTES - 1) / BLOCK_MINUTES;
        return baseCost * blocks;
    }
}
