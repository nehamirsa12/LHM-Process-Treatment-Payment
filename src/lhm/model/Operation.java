package lhm.model;
/** Operation or vaccination: fixed price. */
public class Operation extends TreatmentItem {
    private final String type;
    public Operation(String id, String description, String type, double price) {
        super(id, description, price);
        this.type = type;
    }
    public String getType() { return type; }
    @Override public double getCost() { return baseCost; }
}
