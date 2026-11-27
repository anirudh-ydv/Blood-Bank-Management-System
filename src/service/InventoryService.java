package service;

import exception.ExpiredUnitException;
import exception.InsufficientStockException;
import exception.InvalidInputException;
import model.BloodUnit;
import util.BloodCompatibility;
import util.DataStore;

import java.io.IOException;
import java.time.LocalDate;
import java.util.*;

/**
 * Blood stock management. A HashMap holds units per blood group; each list is
 * kept sorted by expiry date so the oldest valid unit is issued first (FEFO).
 * All public methods are synchronized because ExpiryMonitor runs concurrently.
 */
public class InventoryService {
    public static final int SHELF_LIFE_DAYS = 35;

    private final Map<String, List<BloodUnit>> stock = new HashMap<>();
    private int unitCounter = 1;

    public InventoryService() {
        for (String g : BloodCompatibility.ALL_GROUPS) stock.put(g, new ArrayList<>());
    }

    /** Creates a unit collected today with the default shelf life and adds it. */
    public synchronized BloodUnit collectUnit(String group)
            throws InvalidInputException, ExpiredUnitException {
        if (!BloodCompatibility.isValidGroup(group))
            throw new InvalidInputException("Invalid blood group: " + group);
        LocalDate today = LocalDate.now();
        BloodUnit u = new BloodUnit(nextId(), BloodCompatibility.normalize(group),
                today, today.plusDays(SHELF_LIFE_DAYS));
        addUnit(u);
        return u;
    }

    public synchronized String nextId() { return String.format("U%03d", unitCounter++); }

    public synchronized void addUnit(BloodUnit unit) throws ExpiredUnitException, InvalidInputException {
        if (unit == null) throw new InvalidInputException("Blood unit must not be null.");
        if (unit.isExpired())
            throw new ExpiredUnitException("Unit " + unit.getUnitId()
                    + " expired on " + unit.getExpiryDate() + " and cannot be stored.");
        List<BloodUnit> list = stock.get(unit.getBloodGroup());
        if (list == null) throw new InvalidInputException("Invalid blood group: " + unit.getBloodGroup());
        list.add(unit);
        Collections.sort(list); // keeps FEFO order
    }

    /** Used for loading data that may contain expired units (the monitor removes them). */
    public synchronized void addUnitUnchecked(BloodUnit unit) {
        List<BloodUnit> list = stock.get(unit.getBloodGroup());
        list.add(unit);
        Collections.sort(list);
    }

    /** Removes expired units; returns how many were removed. */
    public synchronized int removeExpired() {
        int removed = 0;
        for (List<BloodUnit> list : stock.values()) {
            int before = list.size();
            list.removeIf(BloodUnit::isExpired);
            removed += before - list.size();
        }
        return removed;
    }

    public synchronized int countValid(String group) {
        int c = 0;
        for (BloodUnit u : stock.getOrDefault(BloodCompatibility.normalize(group), List.of()))
            if (!u.isExpired()) c++;
        return c;
    }

    public synchronized int totalValid() {
        int c = 0;
        for (String g : stock.keySet()) c += countValid(g);
        return c;
    }

    public synchronized int countCompatible(String recipientGroup) {
        int c = 0;
        for (String g : BloodCompatibility.suitableDonorGroups(recipientGroup)) c += countValid(g);
        return c;
    }

    /**
     * Issues units for a recipient group: exact group first, then compatible
     * groups; inside each group the oldest valid unit is issued first.
     */
    public synchronized List<BloodUnit> issue(String recipientGroup, int units)
            throws InsufficientStockException, InvalidInputException {
        if (!BloodCompatibility.isValidGroup(recipientGroup))
            throw new InvalidInputException("Invalid blood group: " + recipientGroup);
        if (units <= 0) throw new InvalidInputException("Units required must be positive.");

        int available = countCompatible(recipientGroup);
        if (available < units)
            throw new InsufficientStockException("Requested " + units + " unit(s) of "
                    + recipientGroup + " but only " + available + " compatible valid unit(s) available.");

        List<BloodUnit> issued = new ArrayList<>();
        for (String g : BloodCompatibility.suitableDonorGroups(recipientGroup)) {
            Iterator<BloodUnit> it = stock.get(g).iterator();
            while (it.hasNext() && issued.size() < units) {
                BloodUnit u = it.next();
                if (u.isExpired()) continue; // never issue expired units
                issued.add(u);
                it.remove();
            }
            if (issued.size() == units) break;
        }
        return issued;
    }

    public synchronized List<BloodUnit> getAllUnits() {
        List<BloodUnit> all = new ArrayList<>();
        for (String g : BloodCompatibility.ALL_GROUPS) all.addAll(stock.get(g));
        return all;
    }

    public synchronized List<BloodUnit> searchByGroup(String group) {
        return new ArrayList<>(stock.getOrDefault(BloodCompatibility.normalize(group), List.of()));
    }

    public synchronized List<BloodUnit> expiringWithin(int days) {
        LocalDate limit = LocalDate.now().plusDays(days);
        List<BloodUnit> result = new ArrayList<>();
        for (BloodUnit u : getAllUnits())
            if (!u.isExpired() && !u.getExpiryDate().isAfter(limit)) result.add(u);
        Collections.sort(result);
        return result;
    }

    public synchronized Optional<LocalDate> nearestExpiry(String group) {
        for (BloodUnit u : stock.getOrDefault(group, List.of()))
            if (!u.isExpired()) return Optional.of(u.getExpiryDate());
        return Optional.empty();
    }

    /** Text summary used by console and GUI. */
    public synchronized String summaryReport() {
        StringBuilder sb = new StringBuilder();
        sb.append("BLOOD INVENTORY SUMMARY\n");
        sb.append(String.format("%-8s %-17s %s%n", "Group", "Available units", "Nearest expiry"));
        for (String g : BloodCompatibility.ALL_GROUPS) {
            sb.append(String.format("%-8s %-17d %s%n", g, countValid(g),
                    nearestExpiry(g).map(LocalDate::toString).orElse("-")));
        }
        sb.append("Total valid units: ").append(totalValid()).append('\n');
        return sb.toString();
    }

    public synchronized void save() throws IOException {
        DataStore.save("inventory.dat", new ArrayList<>(getAllUnits()));
    }

    public synchronized void load() throws IOException, ClassNotFoundException {
        ArrayList<BloodUnit> loaded = DataStore.load("inventory.dat");
        if (loaded != null) {
            for (List<BloodUnit> l : stock.values()) l.clear();
            for (BloodUnit u : loaded) addUnitUnchecked(u);
            unitCounter = loaded.size() + 1;
        }
    }

    /** 12 sample units covering all 8 groups, incl. near-expiry and one expired unit. */
    public synchronized void loadSampleData() {
        LocalDate t = LocalDate.now();
        String[][] data = {
            {"A+", "10"}, {"A+", "20"}, {"A+", "5"},
            {"A-", "12"}, {"B+", "25"}, {"B+", "9"},
            {"B-", "18"}, {"AB+", "3"}, {"AB-", "22"},
            {"O+", "15"}, {"O-", "7"},
            {"O-", "-2"}   // already expired
        };
        for (String[] d : data) {
            int daysLeft = Integer.parseInt(d[1]);
            addUnitUnchecked(new BloodUnit(nextId(), d[0],
                    t.plusDays(daysLeft).minusDays(SHELF_LIFE_DAYS), t.plusDays(daysLeft)));
        }
    }
}
