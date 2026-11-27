package model;

import java.io.Serializable;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

/** Abstract blood request; subclasses define priority (polymorphism). */
public abstract class Request implements Serializable {
    private static final long serialVersionUID = 1L;

    private final String requestId;
    private final Hospital hospital;
    private final String bloodGroup;
    private final int unitsRequired;
    private final LocalDateTime createdAt = LocalDateTime.now();
    private String status = "PENDING";
    private final List<String> allocatedUnitIds = new ArrayList<>();

    protected Request(String requestId, Hospital hospital, String bloodGroup, int unitsRequired) {
        this.requestId = requestId;
        this.hospital = hospital;
        this.bloodGroup = bloodGroup;
        this.unitsRequired = unitsRequired;
    }

    /** Lower value = higher priority. */
    public abstract int getPriority();

    /** Human readable request type. */
    public abstract String getType();

    public String getRequestId() { return requestId; }
    public Hospital getHospital() { return hospital; }
    public String getBloodGroup() { return bloodGroup; }
    public int getUnitsRequired() { return unitsRequired; }
    public LocalDateTime getCreatedAt() { return createdAt; }
    public String getStatus() { return status; }
    public void setStatus(String status) { this.status = status; }
    public List<String> getAllocatedUnitIds() { return allocatedUnitIds; }

    @Override
    public String toString() {
        return String.format("%s | %-9s | %s | %s x%d | %s %s", requestId, getType(),
                hospital.getName(), bloodGroup, unitsRequired, status,
                allocatedUnitIds.isEmpty() ? "" : allocatedUnitIds);
    }
}
