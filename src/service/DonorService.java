package service;

import exception.DonorIneligibleException;
import exception.InvalidInputException;
import model.Donor;
import util.BloodCompatibility;
import util.DataStore;

import java.io.IOException;
import java.time.LocalDate;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.List;
import java.util.stream.Collectors;

/** Donor registration, eligibility checks and search. */
public class DonorService {
    public static final int MIN_AGE = 18;
    public static final int MAX_AGE = 65;
    public static final int MIN_GAP_DAYS = 90;

    private final List<Donor> donors = new ArrayList<>();
    private int counter = 1;

    public synchronized Donor register(String name, int age, String contact,
                                       String bloodGroup, LocalDate lastDonation)
            throws InvalidInputException, DonorIneligibleException {
        if (name == null || name.isBlank())
            throw new InvalidInputException("Donor name must not be empty.");
        if (!BloodCompatibility.isValidGroup(bloodGroup))
            throw new InvalidInputException("Invalid blood group: " + bloodGroup);
        if (contact == null || contact.isBlank())
            throw new InvalidInputException("Contact must not be empty.");

        if (age < MIN_AGE || age > MAX_AGE)
            throw new DonorIneligibleException("Donor age must be between "
                    + MIN_AGE + " and " + MAX_AGE + " (was " + age + ").");
        if (lastDonation != null) {
            long gap = ChronoUnit.DAYS.between(lastDonation, LocalDate.now());
            if (gap < MIN_GAP_DAYS)
                throw new DonorIneligibleException("Minimum gap between donations is "
                        + MIN_GAP_DAYS + " days; only " + gap + " days have passed.");
        }
        Donor d = new Donor(String.format("D%03d", counter++), name.trim(), age,
                contact.trim(), BloodCompatibility.normalize(bloodGroup), lastDonation);
        donors.add(d);
        return d;
    }

    public synchronized List<Donor> getAll() { return new ArrayList<>(donors); }

    public synchronized List<Donor> searchByGroup(String group) {
        String g = BloodCompatibility.normalize(group);
        return donors.stream().filter(d -> d.getBloodGroup().equals(g)).collect(Collectors.toList());
    }

    public synchronized List<Donor> searchByName(String text) {
        String t = text == null ? "" : text.toLowerCase();
        return donors.stream().filter(d -> d.getName().toLowerCase().contains(t)).collect(Collectors.toList());
    }

    public synchronized void save() throws IOException {
        DataStore.save("donors.dat", new ArrayList<>(donors));
    }

    public synchronized void load() throws IOException, ClassNotFoundException {
        ArrayList<Donor> loaded = DataStore.load("donors.dat");
        if (loaded != null) {
            donors.clear();
            donors.addAll(loaded);
            counter = donors.size() + 1;
        }
    }

    public synchronized boolean isEmpty() { return donors.isEmpty(); }
}
