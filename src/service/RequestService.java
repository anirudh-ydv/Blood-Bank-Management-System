package service;

import exception.InsufficientStockException;
import exception.InvalidInputException;
import model.*;
import util.BloodCompatibility;
import util.DataStore;

import java.io.IOException;
import java.util.*;

/** Creates blood requests and processes them: emergency first, then routine. */
public class RequestService {
    private final InventoryService inventory;
    private final List<Request> allRequests = new ArrayList<>();
    private final PriorityQueue<Request> pending = new PriorityQueue<>(
            Comparator.comparingInt(Request::getPriority)
                      .thenComparing(Request::getCreatedAt)
                      .thenComparing(Request::getRequestId));
    private int counter = 101;

    public RequestService(InventoryService inventory) {
        this.inventory = inventory;
    }

    public synchronized Request createRequest(Hospital hospital, String group,
                                              int units, boolean emergency)
            throws InvalidInputException {
        if (hospital == null) throw new InvalidInputException("Hospital is required.");
        if (!BloodCompatibility.isValidGroup(group))
            throw new InvalidInputException("Invalid blood group: " + group);
        if (units <= 0) throw new InvalidInputException("Units required must be positive.");

        String id = "REQ-" + counter++;
        String g = BloodCompatibility.normalize(group);
        Request r = emergency ? new EmergencyRequest(id, hospital, g, units)
                              : new RoutineRequest(id, hospital, g, units);
        allRequests.add(r);
        pending.add(r);
        return r;
    }

    /** Processes all pending requests in priority order; returns log lines. */
    public synchronized List<String> processPending() {
        List<String> log = new ArrayList<>();
        if (pending.isEmpty()) {
            log.add("No pending requests.");
            return log;
        }
        while (!pending.isEmpty()) {
            Request r = pending.poll();
            log.add("Processing " + r.getRequestId() + " (" + r.getType() + ") for "
                    + r.getHospital().getName() + " - " + r.getBloodGroup() + " x" + r.getUnitsRequired());
            try {
                boolean exact = inventory.countValid(r.getBloodGroup()) >= r.getUnitsRequired();
                List<BloodUnit> units = inventory.issue(r.getBloodGroup(), r.getUnitsRequired());
                for (BloodUnit u : units) r.getAllocatedUnitIds().add(u.getUnitId());
                r.setStatus("FULFILLED");
                log.add("  " + (exact ? "Exact group stock used." : "Compatible stock used (exact group short)."));
                for (BloodUnit u : units) log.add("  Issued (FEFO): " + u);
            } catch (InsufficientStockException | InvalidInputException e) {
                r.setStatus("REJECTED");
                log.add("  FAILED: " + e.getMessage());
            }
        }
        return log;
    }

    public synchronized List<Request> getAll() { return new ArrayList<>(allRequests); }
    public synchronized int pendingCount() { return pending.size(); }

    public synchronized String summaryReport() {
        int emergency = 0, routine = 0, pend = 0, done = 0, rej = 0;
        for (Request r : allRequests) {
            if (r instanceof EmergencyRequest) emergency++; else routine++;
            switch (r.getStatus()) {
                case "PENDING" -> pend++;
                case "FULFILLED" -> done++;
                default -> rej++;
            }
        }
        return "REQUEST SUMMARY\n"
             + "Total: " + allRequests.size() + " (Emergency " + emergency + ", Routine " + routine + ")\n"
             + "Pending: " + pend + " | Fulfilled: " + done + " | Rejected: " + rej + "\n";
    }

    public synchronized void save() throws IOException {
        DataStore.save("requests.dat", new ArrayList<>(allRequests));
    }

    public synchronized void load() throws IOException, ClassNotFoundException {
        ArrayList<Request> loaded = DataStore.load("requests.dat");
        if (loaded != null) {
            allRequests.clear();
            pending.clear();
            allRequests.addAll(loaded);
            for (Request r : loaded) if ("PENDING".equals(r.getStatus())) pending.add(r);
            counter = 101 + loaded.size();
        }
    }
}
