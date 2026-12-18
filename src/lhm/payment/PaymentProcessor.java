package lhm.payment;

/** Implementor side of the Bridge pattern (Task 4). */
public interface PaymentProcessor {
    boolean authorise(double amount, String ref);
    TxResult execute(double amount);
    boolean refund(String txnId);
    String getProcessorName();
}
