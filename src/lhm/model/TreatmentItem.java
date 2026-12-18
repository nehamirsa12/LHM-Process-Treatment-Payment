package lhm.model;

import lhm.ocl.Ocl;

/**
 * Abstract chargeable item of a treatment (Task 2 class diagram).
 * OCL  context TreatmentItem
 *      inv BR-05: baseCost >= 0 and description->notEmpty()
 */
public abstract class TreatmentItem {
    private final String itemId;
    private final String description;
    protected final double baseCost;

    protected TreatmentItem(String itemId, String description, double baseCost) {
        Ocl.inv("BR-05", itemId != null && !itemId.trim().isEmpty(), "itemId must not be empty");
        Ocl.inv("BR-05", description != null && !description.trim().isEmpty(), "description must not be empty");
        Ocl.inv("BR-05", baseCost >= 0, "baseCost must not be negative");
        this.itemId = itemId;
        this.description = description;
        this.baseCost = baseCost;
    }
    public String getItemId() { return itemId; }
    public String getDescription() { return description; }
    /** Polymorphic cost calculation, overridden by every subclass. */
    public abstract double getCost();
}
