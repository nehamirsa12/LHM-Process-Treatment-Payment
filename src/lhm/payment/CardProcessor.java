package lhm.payment;

/** Concrete implementor: card network gateway (simulated). A1 class diagram attributes: gatewayUrl, merchantId. */
public class CardProcessor implements PaymentProcessor {
    private final String gatewayUrl = "https://gateway.example/card";
    private final String merchantId = "LHM-001";
    private final SimulatedGateway gateway;

    public CardProcessor() { this(0); }
    /** @param declines number of authorisations the simulated gateway refuses before approving */
    public CardProcessor(int declines) { this.gateway = new SimulatedGateway("CAR", declines); }

    public String getGatewayUrl() { return gatewayUrl; }
    public String getMerchantId() { return merchantId; }

    @Override public boolean authorise(double amount, String ref) { return gateway.authorise(amount); }
    @Override public TxResult execute(double amount) { return gateway.execute(amount); }
    @Override public boolean refund(String txnId) { return gateway.refund(txnId); }
    @Override public String getProcessorName() { return "CardProcessor"; }
}
