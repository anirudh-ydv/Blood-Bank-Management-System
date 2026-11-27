package ui;

import exception.*;
import model.*;
import util.BloodCompatibility;

import javax.swing.*;
import javax.swing.table.DefaultTableModel;
import java.awt.*;
import java.time.LocalDate;
import java.time.format.DateTimeParseException;
import java.util.List;

/** Swing interface: login, donor registration, inventory, requests, search and reports. */
public class BloodBankGUI extends JFrame {
    private final Staff staff = new Staff("S1", "Blood Bank Staff", 30, "0000000000", "staff", "staff123");
    private final Admin admin = new Admin("A1", "Administrator", 40, "0000000001", "admin", "admin123");

    private final DefaultTableModel donorModel = new DefaultTableModel(
            new String[]{"ID", "Name", "Age", "Group", "Contact", "Last donation"}, 0);
    private final DefaultTableModel stockModel = new DefaultTableModel(
            new String[]{"Unit ID", "Group", "Collected", "Expires", "Status"}, 0);
    private final DefaultTableModel requestModel = new DefaultTableModel(
            new String[]{"Request", "Type", "Hospital", "Group", "Units", "Status", "Allocated"}, 0);
    private final JTextArea reportArea = new JTextArea();
    private final JTextArea logArea = new JTextArea(6, 40);
    private final JLabel statusBar = new JLabel(" Ready");

    public BloodBankGUI() {
        super("Smart Blood Bank Management System");
        setDefaultCloseOperation(DO_NOTHING_ON_CLOSE);
        setSize(900, 600);
        setLocationRelativeTo(null);

        if (!login()) {
            System.exit(0);
        }

        JTabbedPane tabs = new JTabbedPane();
        tabs.addTab("Donors", donorPanel());
        tabs.addTab("Inventory", inventoryPanel());
        tabs.addTab("Blood Requests", requestPanel());
        tabs.addTab("Search & Reports", searchPanel());
        add(tabs, BorderLayout.CENTER);
        add(statusBar, BorderLayout.SOUTH);

        addWindowListener(new java.awt.event.WindowAdapter() {
            @Override
            public void windowClosing(java.awt.event.WindowEvent e) {
                try {
                    Main.saveAll();
                } catch (Exception ex) {
                    JOptionPane.showMessageDialog(BloodBankGUI.this, "Save failed: " + ex.getMessage());
                }
                System.exit(0);
            }
        });
        refreshAll();
    }

    // ---------------- login ----------------
    private boolean login() {
        JTextField user = new JTextField();
        JPasswordField pass = new JPasswordField();
        Object[] form = {"Username (staff / admin):", user, "Password:", pass};
        for (int attempt = 0; attempt < 3; attempt++) {
            int r = JOptionPane.showConfirmDialog(this, form, "Login", JOptionPane.OK_CANCEL_OPTION);
            if (r != JOptionPane.OK_OPTION) return false;
            String u = user.getText().trim();
            String p = new String(pass.getPassword());
            if (staff.authenticate(u, p) || admin.authenticate(u, p)) return true;
            JOptionPane.showMessageDialog(this, "Invalid credentials.", "Login failed", JOptionPane.ERROR_MESSAGE);
        }
        return false;
    }

    // ---------------- donors ----------------
    private JPanel donorPanel() {
        JTextField name = new JTextField(12), age = new JTextField(4), contact = new JTextField(10),
                last = new JTextField(9);
        JComboBox<String> group = new JComboBox<>(BloodCompatibility.ALL_GROUPS.toArray(new String[0]));
        JButton add = new JButton("Register donor");

        add.addActionListener(e -> {
            try {
                LocalDate lastDate = null;
                if (!last.getText().isBlank()) {
                    try {
                        lastDate = LocalDate.parse(last.getText().trim());
                    } catch (DateTimeParseException ex) {
                        throw new InvalidInputException("Date must be yyyy-MM-dd.");
                    }
                }
                int a;
                try {
                    a = Integer.parseInt(age.getText().trim());
                } catch (NumberFormatException ex) {
                    throw new InvalidInputException("Age must be a number.");
                }
                Donor d = Main.donors.register(name.getText(), a, contact.getText(),
                        (String) group.getSelectedItem(), lastDate);
                status("Registered " + d.getName() + " (" + d.getId() + ")");
                name.setText(""); age.setText(""); contact.setText(""); last.setText("");
                refreshAll();
            } catch (InvalidInputException | DonorIneligibleException ex) {
                error(ex.getMessage());
            }
        });

        JPanel form = new JPanel(new FlowLayout(FlowLayout.LEFT));
        form.add(new JLabel("Name")); form.add(name);
        form.add(new JLabel("Age")); form.add(age);
        form.add(new JLabel("Group")); form.add(group);
        form.add(new JLabel("Contact")); form.add(contact);
        form.add(new JLabel("Last donation (yyyy-MM-dd)")); form.add(last);
        form.add(add);

        JPanel p = new JPanel(new BorderLayout());
        p.add(form, BorderLayout.NORTH);
        p.add(new JScrollPane(new JTable(donorModel)), BorderLayout.CENTER);
        return p;
    }

    // ---------------- inventory ----------------
    private JPanel inventoryPanel() {
        JComboBox<String> group = new JComboBox<>(BloodCompatibility.ALL_GROUPS.toArray(new String[0]));
        JButton add = new JButton("Add unit (collected today)");
        JButton purge = new JButton("Remove expired now");

        add.addActionListener(e -> {
            try {
                BloodUnit u = Main.inventory.collectUnit((String) group.getSelectedItem());
                status("Added unit " + u.getUnitId());
                refreshAll();
            } catch (InvalidInputException | ExpiredUnitException ex) {
                error(ex.getMessage());
            }
        });
        purge.addActionListener(e -> {
            status("Removed " + Main.inventory.removeExpired() + " expired unit(s)");
            refreshAll();
        });

        JPanel top = new JPanel(new FlowLayout(FlowLayout.LEFT));
        top.add(new JLabel("Blood group")); top.add(group); top.add(add); top.add(purge);

        JPanel p = new JPanel(new BorderLayout());
        p.add(top, BorderLayout.NORTH);
        p.add(new JScrollPane(new JTable(stockModel)), BorderLayout.CENTER);
        return p;
    }

    // ---------------- requests ----------------
    private JPanel requestPanel() {
        JComboBox<Hospital> hospital = new JComboBox<>(Main.hospitals.toArray(new Hospital[0]));
        JComboBox<String> group = new JComboBox<>(BloodCompatibility.ALL_GROUPS.toArray(new String[0]));
        JSpinner units = new JSpinner(new SpinnerNumberModel(1, 1, 20, 1));
        JCheckBox emergency = new JCheckBox("Emergency");
        JButton create = new JButton("Create request");
        JButton process = new JButton("Process pending");

        create.addActionListener(e -> {
            try {
                Request r = Main.requests.createRequest((Hospital) hospital.getSelectedItem(),
                        (String) group.getSelectedItem(), (Integer) units.getValue(), emergency.isSelected());
                status("Created " + r.getRequestId());
                refreshAll();
            } catch (InvalidInputException ex) {
                error(ex.getMessage());
            }
        });
        process.addActionListener(e -> {
            List<String> log = Main.requests.processPending();
            logArea.setText(String.join("\n", log));
            status("Processed pending requests");
            refreshAll();
        });

        JPanel form = new JPanel(new FlowLayout(FlowLayout.LEFT));
        form.add(new JLabel("Hospital")); form.add(hospital);
        form.add(new JLabel("Group")); form.add(group);
        form.add(new JLabel("Units")); form.add(units);
        form.add(emergency); form.add(create); form.add(process);

        logArea.setEditable(false);
        JPanel p = new JPanel(new BorderLayout());
        p.add(form, BorderLayout.NORTH);
        p.add(new JScrollPane(new JTable(requestModel)), BorderLayout.CENTER);
        p.add(new JScrollPane(logArea), BorderLayout.SOUTH);
        return p;
    }

    // ---------------- search & reports ----------------
    private JPanel searchPanel() {
        JTextField query = new JTextField(12);
        JComboBox<String> mode = new JComboBox<>(new String[]{"Blood group", "Donor name", "Expiring within N days"});
        JButton search = new JButton("Search");
        JButton report = new JButton("Stock + request report");

        search.addActionListener(e -> {
            StringBuilder sb = new StringBuilder();
            String q = query.getText().trim();
            switch ((String) mode.getSelectedItem()) {
                case "Blood group" -> {
                    sb.append("Donors:\n");
                    Main.donors.searchByGroup(q).forEach(d -> sb.append("  ").append(d).append('\n'));
                    sb.append("Units:\n");
                    Main.inventory.searchByGroup(q).forEach(u -> sb.append("  ").append(u).append('\n'));
                }
                case "Donor name" ->
                    Main.donors.searchByName(q).forEach(d -> sb.append(d).append('\n'));
                default -> {
                    try {
                        Main.inventory.expiringWithin(Integer.parseInt(q))
                                .forEach(u -> sb.append(u).append('\n'));
                    } catch (NumberFormatException ex) {
                        sb.append("Enter a number of days.");
                    }
                }
            }
            reportArea.setText(sb.length() == 0 ? "No results." : sb.toString());
        });
        report.addActionListener(e -> reportArea.setText(
                Main.inventory.summaryReport() + "\n" + Main.requests.summaryReport()));

        reportArea.setEditable(false);
        reportArea.setFont(new Font(Font.MONOSPACED, Font.PLAIN, 13));
        JPanel top = new JPanel(new FlowLayout(FlowLayout.LEFT));
        top.add(mode); top.add(query); top.add(search); top.add(report);

        JPanel p = new JPanel(new BorderLayout());
        p.add(top, BorderLayout.NORTH);
        p.add(new JScrollPane(reportArea), BorderLayout.CENTER);
        return p;
    }

    // ---------------- helpers ----------------
    private void refreshAll() {
        donorModel.setRowCount(0);
        for (Donor d : Main.donors.getAll())
            donorModel.addRow(new Object[]{d.getId(), d.getName(), d.getAge(), d.getBloodGroup(),
                    d.getContact(), d.getLastDonationDate() == null ? "-" : d.getLastDonationDate()});

        stockModel.setRowCount(0);
        for (BloodUnit u : Main.inventory.getAllUnits())
            stockModel.addRow(new Object[]{u.getUnitId(), u.getBloodGroup(), u.getCollectionDate(),
                    u.getExpiryDate(), u.isExpired() ? "EXPIRED" : "Valid"});

        requestModel.setRowCount(0);
        for (Request r : Main.requests.getAll())
            requestModel.addRow(new Object[]{r.getRequestId(), r.getType(), r.getHospital().getName(),
                    r.getBloodGroup(), r.getUnitsRequired(), r.getStatus(), r.getAllocatedUnitIds()});
    }

    private void status(String msg) { statusBar.setText(" " + msg); }

    private void error(String msg) {
        JOptionPane.showMessageDialog(this, msg, "Error", JOptionPane.ERROR_MESSAGE);
        status("Error: " + msg);
    }
}
