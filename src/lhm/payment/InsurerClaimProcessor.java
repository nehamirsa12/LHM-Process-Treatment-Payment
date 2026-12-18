package lhm.payment;

/** Concrete implementor: insurer claim API (simulated). A1 class diagram attributes: insurerApi, claimFormat. */
public class InsurerClaimProcessor implements PaymentProcessor {
    private final String insurerApi = "https://insurer.example/api";
    private final String claimFormat = "XML-1.0";
    private final SimulatedGateway gateway;

    public InsurerClaimProcessor() { this(0); }
    /** @param declines number of authorisations the simulated gateway refuses before approving */
    public InsurerClaimProcessor(int declines) { this.gateway = new SimulatedGateway("INS", declines); }

    public String getInsurerApi() { return insurerApi; }
    public String getClaimFormat() { return claimFormat; }

    @Override public boolean authorise(double amount, String ref) { return gateway.authorise(amount); }
    @Override public TxResult execute(double amount) { return gateway.execute(amount); }
    @Override public boolean refund(String txnId) { return gateway.refund(txnId); }
    @Override public String getProcessorName() { return "InsurerClaimProcessor"; }
}
