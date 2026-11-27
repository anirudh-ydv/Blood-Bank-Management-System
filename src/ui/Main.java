package ui;

import exception.*;
import model.*;
import service.*;

import java.time.LocalDate;
import java.time.format.DateTimeParseException;
import java.util.List;
import java.util.Scanner;

/** Console entry point. Run with argument "gui" to open the Swing interface. */
public class Main {
    public static final DonorService donors = new DonorService();
    public static final InventoryService inventory = new InventoryService();
    public static final RequestService requests = new RequestService(inventory);
    public static final List<Hospital> hospitals = List.of(
            new Hospital("H1", "City Care Hospital", "Greater Noida"),
            new Hospital("H2", "Sunrise Medical Centre", "Noida"),
            new Hospital("H3", "Metro Heart Institute", "Delhi"),
            new Hospital("H4", "Lifeline Hospital", "Ghaziabad"));

    private static final Scanner sc = new Scanner(System.in);
    private static ExpiryMonitor monitor;

    /** Loads saved data (or sample data on first run) and starts the expiry monitor. */
    public static void init() {
        try {
            donors.load();
            inventory.load();
            requests.load();
        } catch (Exception e) {
            System.out.println("Could not load saved data (" + e.getMessage() + "). Starting fresh.");
        }
        if (donors.isEmpty() && inventory.getAllUnits().isEmpty()) loadSampleDonors();
        if (inventory.getAllUnits().isEmpty()) inventory.loadSampleData();
        monitor = new ExpiryMonitor(inventory, 5000);
        monitor.start();
    }

    private static void loadSampleDonors() {
        Object[][] d = {
            {"Rahul Verma", 28, "9810000001", "O+", null},
            {"Priya Sharma", 24, "9810000002", "A+", null},
            {"Amit Singh", 35, "9810000003", "B+", LocalDate.now().minusDays(200)},
            {"Neha Gupta", 30, "9810000004", "AB-", null},
            {"Karan Mehta", 41, "9810000005", "O-", LocalDate.now().minusDays(120)}};
        for (Object[] x : d) {
            try {
                donors.register((String) x[0], (Integer) x[1], (String) x[2], (String) x[3], (LocalDate) x[4]);
            } catch (InvalidInputException | DonorIneligibleException e) {
                System.out.println("Sample donor skipped: " + e.getMessage());
            }
        }
    }

    public static void saveAll() throws java.io.IOException {
        donors.save();
        inventory.save();
        requests.save();
    }

    public static void main(String[] args) {
        init();
        if (args.length > 0 && args[0].equalsIgnoreCase("gui")) {
            javax.swing.SwingUtilities.invokeLater(() -> new BloodBankGUI().setVisible(true));
            return;
        }

        System.out.println("=== SMART BLOOD BANK MANAGEMENT SYSTEM ===");
        System.out.println("Loaded records: " + donors.getAll().size() + " donors | 8 blood groups | "
                + inventory.getAllUnits().size() + " inventory units");
        System.out.println("Expiry monitor: RUNNING (background thread)");

        boolean running = true;
        while (running) {
            showMenu();
            System.out.print("Choice: ");
            String choice = sc.nextLine().trim();
            try {
                switch (choice) {
                    case "1" -> registerDonor();
                    case "2" -> donors.getAll().forEach(System.out::println);
                    case "3" -> addBloodUnit();
                    case "4" -> System.out.println("\n" + inventory.summaryReport());
                    case "5" -> createRequest();
                    case "6" -> requests.processPending().forEach(System.out::println);
                    case "7" -> search();
                    case "8" -> printReports();
                    case "9" -> { saveAll(); System.out.println("Records saved."); }
                    case "0" -> running = false;
                    default -> System.out.println("Invalid menu option.");
                }
            } catch (InvalidInputException | DonorIneligibleException | ExpiredUnitException e) {
                System.out.println("ERROR: " + e.getMessage());
            } catch (Exception e) {
                System.out.println("Unexpected error: " + e.getMessage());
            }
            if (running) {
                System.out.print("Press Enter to continue...");
                sc.nextLine();
            }
        }
        try {
            saveAll();
            System.out.println("Records saved. Goodbye!");
        } catch (Exception e) {
            System.out.println("Could not save records: " + e.getMessage());
        }
        monitor.stopMonitor();
    }

    private static void showMenu() {
        System.out.println("\n--------------- MAIN MENU ---------------");
        System.out.println("1. Register donor");
        System.out.println("2. View donor records");
        System.out.println("3. Add blood unit to inventory");
        System.out.println("4. View blood inventory");
        System.out.println("5. Create blood request");
        System.out.println("6. Process pending requests");
        System.out.println("7. Search donor / blood group");
        System.out.println("8. View stock and request reports");
        System.out.println("9. Save records");
        System.out.println("0. Exit");
        System.out.println("-----------------------------------------");
    }

    private static void registerDonor() throws InvalidInputException, DonorIneligibleException {
        System.out.print("Name: ");
        String name = sc.nextLine();
        int age = readInt("Age: ");
        System.out.print("Contact: ");
        String contact = sc.nextLine();
        System.out.print("Blood group (e.g. O+): ");
        String group = sc.nextLine();
        System.out.print("Last donation date (yyyy-MM-dd, blank if none): ");
        String last = sc.nextLine().trim();
        LocalDate lastDate = null;
        if (!last.isEmpty()) {
            try {
                lastDate = LocalDate.parse(last);
            } catch (DateTimeParseException e) {
                throw new InvalidInputException("Date must be in yyyy-MM-dd format.");
            }
        }
        Donor d = donors.register(name, age, contact, group, lastDate);
        System.out.println("Donor registered: " + d);
    }

    private static void addBloodUnit() throws InvalidInputException, ExpiredUnitException {
        System.out.print("Blood group of new unit: ");
        BloodUnit u = inventory.collectUnit(sc.nextLine());
        System.out.println("Unit added: " + u);
    }

    private static void createRequest() throws InvalidInputException {
        System.out.println("\nNEW BLOOD REQUEST");
        for (int i = 0; i < hospitals.size(); i++)
            System.out.println((i + 1) + ". " + hospitals.get(i));
        int h = readInt("Hospital number: ");
        if (h < 1 || h > hospitals.size()) throw new InvalidInputException("Unknown hospital number.");
        System.out.print("Required blood group: ");
        String group = sc.nextLine();
        int units = readInt("Units required: ");
        System.out.print("Request type (E = Emergency, R = Routine): ");
        boolean emergency = sc.nextLine().trim().equalsIgnoreCase("E");

        Request r = requests.createRequest(hospitals.get(h - 1), group, units, emergency);
        System.out.println("Request created: " + r);
        System.out.println("Compatible valid stock available: " + inventory.countCompatible(r.getBloodGroup()));
        System.out.println("Use option 6 to process pending requests (emergency first).");
    }

    private static void search() throws InvalidInputException {
        System.out.print("Search by (1) donor name or (2) blood group: ");
        String mode = sc.nextLine().trim();
        System.out.print("Enter text: ");
        String text = sc.nextLine();
        if (mode.equals("1")) {
            donors.searchByName(text).forEach(System.out::println);
        } else if (mode.equals("2")) {
            donors.searchByGroup(text).forEach(System.out::println);
            System.out.println("-- Units in stock --");
            inventory.searchByGroup(text).forEach(System.out::println);
        } else {
            throw new InvalidInputException("Choose 1 or 2.");
        }
    }

    private static void printReports() {
        System.out.println("\n" + inventory.summaryReport());
        System.out.println(requests.summaryReport());
        System.out.println("Units expiring within 7 days:");
        inventory.expiringWithin(7).forEach(u -> System.out.println("  " + u));
        System.out.println("\nAll requests:");
        requests.getAll().forEach(r -> System.out.println("  " + r));
    }

    private static int readInt(String prompt) throws InvalidInputException {
        System.out.print(prompt);
        try {
            return Integer.parseInt(sc.nextLine().trim());
        } catch (NumberFormatException e) {
            throw new InvalidInputException("Please enter a valid number.");
        }
    }
}
