package model;

import java.io.Serializable;
import java.time.LocalDate;

/** One collected unit of blood with a limited shelf life. */
public class BloodUnit implements Serializable, Comparable<BloodUnit> {
    private static final long serialVersionUID = 1L;

    private final String unitId;
    private final String bloodGroup;
    private final LocalDate collectionDate;
    private final LocalDate expiryDate;

    public BloodUnit(String unitId, String bloodGroup,
                     LocalDate collectionDate, LocalDate expiryDate) {
        this.unitId = unitId;
        this.bloodGroup = bloodGroup;
        this.collectionDate = collectionDate;
        this.expiryDate = expiryDate;
    }

    public String getUnitId() { return unitId; }
    public String getBloodGroup() { return bloodGroup; }
    public LocalDate getCollectionDate() { return collectionDate; }
    public LocalDate getExpiryDate() { return expiryDate; }

    public boolean isExpired() {
        return expiryDate.isBefore(LocalDate.now());
    }

    /** Oldest expiry first (FEFO ordering). */
    @Override
    public int compareTo(BloodUnit other) {
        return this.expiryDate.compareTo(other.expiryDate);
    }

    @Override
    public String toString() {
        return String.format("%s | %-3s | collected %s | expires %s%s",
                unitId, bloodGroup, collectionDate, expiryDate, isExpired() ? " (EXPIRED)" : "");
    }
}
