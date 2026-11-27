package model;

import java.time.LocalDate;

/** A registered blood donor. */
public class Donor extends Person {
    private static final long serialVersionUID = 1L;

    private final String bloodGroup;
    private LocalDate lastDonationDate; // may be null for first-time donors

    public Donor(String id, String name, int age, String contact,
                 String bloodGroup, LocalDate lastDonationDate) {
        super(id, name, age, contact);
        this.bloodGroup = bloodGroup;
        this.lastDonationDate = lastDonationDate;
    }

    public String getBloodGroup() { return bloodGroup; }
    public LocalDate getLastDonationDate() { return lastDonationDate; }
    public void setLastDonationDate(LocalDate d) { this.lastDonationDate = d; }

    @Override
    public String getRole() { return "Donor"; }

    @Override
    public String toString() {
        return super.toString() + " | " + bloodGroup + " | Last donation: "
                + (lastDonationDate == null ? "never" : lastDonationDate);
    }
}
