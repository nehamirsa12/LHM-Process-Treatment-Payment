package lhm.model;

/** Status values of a Payment. A1 class diagram: Payment.status is a String, so these are String constants. */
public final class PaymentStatus {
    private PaymentStatus() { }
    public static final String PENDING = "PENDING";
    public static final String PAID = "PAID";
    public static final String FAILED = "FAILED";
    public static final String CANCELLED = "CANCELLED";
}
