package lhm.payment;

/** Concrete implementor: bank transfer API (simulated). A1 class diagram attributes: iban, bankApi. */
public class BankTransferProcessor implements PaymentProcessor {
    private final String iban = "GB00LHMB00000000";
    private final String bankApi = "https://bank.example/api";
    private final SimulatedGateway gateway;

    public BankTransferProcessor() { this(0); }
    /** @param declines number of authorisations the simulated gateway refuses before approving */
    public BankTransferProcessor(int declines) { this.gateway = new SimulatedGateway("BNK", declines); }

    public String getIban() { return iban; }
    public String getBankApi() { return bankApi; }

    @Override public boolean authorise(double amount, String ref) { return gateway.authorise(amount); }
    @Override public TxResult execute(double amount) { return gateway.execute(amount); }
    @Override public boolean refund(String txnId) { return gateway.refund(txnId); }
    @Override public String getProcessorName() { return "BankTransferProcessor"; }
}
