package lhm.model;
/** Result of Insurer.verifyPolicy(). */
public class Coverage {
    private final boolean covered;
    private final double coverLimit;
    public Coverage(boolean covered, double coverLimit) { this.covered = covered; this.coverLimit = coverLimit; }
    public boolean isCovered() { return covered; }
    public double getCoverLimit() { return coverLimit; }
}
