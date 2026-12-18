package lhm.model;
import lhm.ocl.Ocl;
/** Medicine or tablets: unit price x quantity. */
public class Medicine extends TreatmentItem {
    private final int quantity;
    public Medicine(String id, String description, int quantity, double unitPrice) {
        super(id, description, unitPrice);
        Ocl.inv("BR-05", quantity > 0, "quantity must be positive");
        this.quantity = quantity;
    }
    public int getQuantity() { return quantity; }
    @Override public double getCost() { return baseCost * quantity; }
}
