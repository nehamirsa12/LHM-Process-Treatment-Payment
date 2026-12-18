package lhm.model;

import lhm.ocl.Ocl;

/** Surgeon or consultant involved in a treatment (A1 class diagram: id, name, specialty, estimateCost()). */
public class Practitioner {
    private final String practitionerId;
    private final String name;
    private final String specialty;

    public Practitioner(String practitionerId, String name, String specialty) {
        Ocl.inv("BR-05", practitionerId != null && !practitionerId.trim().isEmpty(), "practitionerId must not be empty");
        Ocl.inv("BR-05", name != null && !name.trim().isEmpty(), "name must not be empty");
        this.practitionerId = practitionerId; this.name = name; this.specialty = specialty;
    }
    public String getPractitionerId() { return practitionerId; }
    public String getName() { return name; }
    public String getSpecialty() { return specialty; }

    /** Cost estimate agreed with the client at the start (standard fee for the specialty). */
    public double estimateCost() {
        String s = specialty == null ? "" : specialty.toLowerCase();
        if (s.contains("surgeon")) return 600.0;
        if (s.contains("consultant")) return 300.0;
        return 150.0;
    }
}
