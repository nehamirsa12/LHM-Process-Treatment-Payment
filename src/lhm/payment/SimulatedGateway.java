package lhm.payment;

import java.util.HashSet;
import java.util.Set;
import lhm.ocl.Ocl;

/**
 * Behaviour shared by the three simulated gateways, kept by composition so that each concrete
 * processor still implements PaymentProcessor directly (A1 class diagram, Figure 4a).
 * "declines" makes the gateway refuse the first N authorisations (used by tests and the demo).
 */
final class SimulatedGateway {
    private final String prefix;
    private int declinesRemaining;
    private int counter;
    private final Set<String> executed = new HashSet<String>();

    SimulatedGateway(String prefix, int declines) { this.prefix = prefix; this.declinesRemaining = declines; }

    /** OCL: pre BR-07: amount > 0 */
    boolean authorise(double amount) {
        Ocl.pre("BR-07", amount > 0, "cannot authorise a non-positive amount");
        if (declinesRemaining > 0) { declinesRemaining--; return false; }
        return true;
    }
    TxResult execute(double amount) {
        Ocl.pre("BR-07", amount > 0, "cannot execute a non-positive amount");
        String id = prefix + "-" + (++counter);
        executed.add(id);
        return new TxResult(true, id, "executed");
    }
    boolean refund(String txnId) { return executed.remove(txnId); }
}
