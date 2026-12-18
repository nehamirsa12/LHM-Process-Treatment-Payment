package lhm.ocl;

/**
 * Small helper that turns an OCL statement into an executable check.
 * Each call carries the business-rule id (BR-xx) so a failure can be traced
 * back to the OCL catalogue in the report.
 */
public final class Ocl {
    private Ocl() { }

    /** OCL: pre: condition */
    public static void pre(String rule, boolean condition, String message) {
        if (!condition) throw new OclViolationException(rule, "pre", message);
    }
    /** OCL: post: condition */
    public static void post(String rule, boolean condition, String message) {
        if (!condition) throw new OclViolationException(rule, "post", message);
    }
    /** OCL: inv: condition */
    public static void inv(String rule, boolean condition, String message) {
        if (!condition) throw new OclViolationException(rule, "inv", message);
    }
}
