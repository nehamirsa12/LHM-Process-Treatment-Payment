package lhm.payment;
/** Result of executing a transaction on a processor. */
public class TxResult {
    private final boolean success; private final String txnId; private final String message;
    public TxResult(boolean success, String txnId, String message) { this.success = success; this.txnId = txnId; this.message = message; }
    public boolean isSuccess() { return success; }
    public String getTxnId() { return txnId; }
    public String getMessage() { return message; }
}
