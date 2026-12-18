package lhm.ocl;

/** Thrown when an OCL-style precondition, postcondition or invariant is broken. */
public class OclViolationException extends RuntimeException {
    private final String ruleId;
    private final String kind; // "pre", "post" or "inv"

    public OclViolationException(String ruleId, String kind, String message) {
        super("[" + ruleId + " " + kind + "] " + message);
        this.ruleId = ruleId;
        this.kind = kind;
    }
    public String getRuleId() { return ruleId; }
    public String getKind()   { return kind; }
}
