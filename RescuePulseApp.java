import javax.swing.*;
import javax.swing.table.*;
import javax.swing.border.*;
import java.awt.*;
import java.sql.*;
import java.text.SimpleDateFormat;
import java.util.*;
import java.util.List;
import java.io.*;


public class RescuePulseApp {

    public static void main(String[] args) {
        SwingUtilities.invokeLater(() -> {
            try {
                UIManager.setLookAndFeel(UIManager.getSystemLookAndFeelClassName());
            } catch (Exception ignored) {}
            new LoginFrame().setVisible(true);
        });
    }
}

/* =================================================================================
 *  DATABASE CONNECTION + LOGGER
 * ================================================================================= */
class DBConnection {
    // ----------- CHANGE THESE 3 VALUES TO MATCH YOUR MYSQL SETUP -----------
    private static final String URL = "jdbc:mysql://localhost:3306/RescuePulseManagement?useSSL=false&serverTimezone=UTC";
    private static final String USER = "root";
    private static final String PASSWORD = "adannaeemadannaeem261261..meowmeow";
    // -------------------------------------------------------------------------

    private static Connection connection = null;

    public static Connection getConnection() {
        try {
            if (connection == null || connection.isClosed()) {
                Class.forName("com.mysql.cj.jdbc.Driver");
                connection = DriverManager.getConnection(URL, USER, PASSWORD);
            }
        } catch (ClassNotFoundException e) {
            AppLogger.log("MySQL Driver not found: " + e.getMessage());
            JOptionPane.showMessageDialog(null,
                    "MySQL JDBC Driver not found.\nAdd mysql-connector-j .jar to your project (see instructions).",
                    "Driver Error", JOptionPane.ERROR_MESSAGE);
        } catch (SQLException e) {
            AppLogger.log("Connection failed: " + e.getMessage());
            JOptionPane.showMessageDialog(null,
                    "Database connection failed:\n" + e.getMessage(),
                    "Connection Error", JOptionPane.ERROR_MESSAGE);
        }
        return connection;
    }
}

class AppLogger {
    private static final String LOG_FILE = "rescuepulse_error.log";
    public static void log(String message) {
        try (FileWriter fw = new FileWriter(LOG_FILE, true);
             PrintWriter pw = new PrintWriter(fw)) {
            pw.println("[" + new java.util.Date() + "] " + message);
        } catch (IOException ignored) {}
        System.err.println(message);
    }
}

/* =================================================================================
 *  SIMPLE VALIDATION HELPERS
 * ================================================================================= */
class Validator {
    public static boolean isEmpty(String s) { return s == null || s.trim().isEmpty(); }

    public static boolean isValidEmail(String email) {
        return email != null && email.matches("^[\\w.+-]+@[\\w-]+\\.[a-zA-Z]{2,}$");
    }

    public static boolean isValidPhone(String phone) {
        return phone != null && phone.matches("^[0-9+\\-]{7,20}$");
    }

    public static boolean isInteger(String s) {
        try { Integer.parseInt(s.trim()); return true; } catch (Exception e) { return false; }
    }

    public static boolean isDecimal(String s) {
        try { Double.parseDouble(s.trim()); return true; } catch (Exception e) { return false; }
    }
}

/* =================================================================================
 *  COLUMN DEFINITION  (used to dynamically build the Add/Edit form + table)
 * ================================================================================= */
class ColumnDef {
    enum Type { TEXT, PASSWORD, NUMBER, DECIMAL, COMBO, RADIO, CHECKBOX, DATE, DATETIME, TEXTAREA }

    String name;        // DB column name
    String label;        // Label shown on the form
    Type type;
    String[] options;    // for COMBO / RADIO / CHECKBOX(Yes/No)
    boolean primaryKey;
    boolean autoIncrement;
    boolean required;

    ColumnDef(String name, String label, Type type) {
        this(name, label, type, null, false, false, true);
    }

    ColumnDef(String name, String label, Type type, String[] options) {
        this(name, label, type, options, false, false, true);
    }

    ColumnDef(String name, String label, Type type, String[] options,
              boolean primaryKey, boolean autoIncrement, boolean required) {
        this.name = name;
        this.label = label;
        this.type = type;
        this.options = options;
        this.primaryKey = primaryKey;
        this.autoIncrement = autoIncrement;
        this.required = required;
    }

    static ColumnDef pk(String name, String label) {
        return new ColumnDef(name, label, Type.NUMBER, null, true, true, false);
    }
}

/* =================================================================================
 *  GENERIC CRUD PANEL  -> Reused for every table (Patients, Hospitals, Drivers ...)
 *  Provides: JTable with data, search box, Add/Edit/Delete/Refresh buttons,
 *  an "Action" column with a Delete button INSIDE the table, and a dynamically
 *  generated Add/Edit dialog (same form reused for both operations).
 * ================================================================================= */
class CrudPanel extends JPanel {

    private final String tableName;
    private final List<ColumnDef> columns;
    private final Connection conn;
    private DefaultTableModel model;
    private JTable table;
    private JTextField searchField;

    public CrudPanel(String tableName, List<ColumnDef> columns) {
        this.tableName = tableName;
        this.columns = columns;
        this.conn = DBConnection.getConnection();
        buildUI();
        loadData(null);
    }

    private void buildUI() {
        setLayout(new BorderLayout(8, 8));
        setBorder(new EmptyBorder(8, 8, 8, 8));

        // ---- Top search panel ----
        JPanel topPanel = new JPanel(new FlowLayout(FlowLayout.LEFT));
        topPanel.setBorder(BorderFactory.createTitledBorder(tableName + " - Search"));
        searchField = new JTextField(20);
        JButton searchBtn = new JButton("Search");
        JButton clearBtn = new JButton("Clear");
        topPanel.add(new JLabel("Keyword:"));
        topPanel.add(searchField);
        topPanel.add(searchBtn);
        topPanel.add(clearBtn);
        add(topPanel, BorderLayout.NORTH);

        // ---- Table ----
        String[] headers = new String[columns.size() + 1];
        for (int i = 0; i < columns.size(); i++) headers[i] = columns.get(i).label;
        headers[columns.size()] = "Action";

        model = new DefaultTableModel(headers, 0) {
            @Override public boolean isCellEditable(int row, int col) { return col == columns.size(); }
        };
        table = new JTable(model);
        table.setRowHeight(28);
        table.getColumnModel().getColumn(columns.size()).setCellRenderer(new ButtonRenderer());
        table.getColumnModel().getColumn(columns.size()).setCellEditor(new ButtonEditor());
        JScrollPane scrollPane = new JScrollPane(table);
        scrollPane.setVerticalScrollBarPolicy(JScrollPane.VERTICAL_SCROLLBAR_AS_NEEDED);
        add(scrollPane, BorderLayout.CENTER);

        // ---- Bottom buttons ----
        JPanel bottomPanel = new JPanel(new FlowLayout(FlowLayout.RIGHT));
        JButton addBtn = new JButton("Add New");
        JButton editBtn = new JButton("Edit Selected");
        JButton refreshBtn = new JButton("Refresh");
        bottomPanel.add(addBtn);
        bottomPanel.add(editBtn);
        bottomPanel.add(refreshBtn);
        add(bottomPanel, BorderLayout.SOUTH);

        searchBtn.addActionListener(e -> loadData(searchField.getText().trim()));
        clearBtn.addActionListener(e -> { searchField.setText(""); loadData(null); });
        refreshBtn.addActionListener(e -> loadData(null));
        addBtn.addActionListener(e -> openForm(null));
        editBtn.addActionListener(e -> {
            int row = table.getSelectedRow();
            if (row < 0) {
                JOptionPane.showMessageDialog(this, "Please select a row to edit.", "No Selection", JOptionPane.WARNING_MESSAGE);
                return;
            }
            openForm(row);
        });
    }

    /** Loads data from DB into the table, optional keyword search across all text columns. */
    void loadData(String keyword) {
        model.setRowCount(0);
        if (conn == null) return;
        StringBuilder sql = new StringBuilder("SELECT * FROM " + tableName);
        List<String> params = new ArrayList<>();
        if (keyword != null && !keyword.isEmpty()) {
            List<String> likeParts = new ArrayList<>();
            for (ColumnDef c : columns) {
                if (c.type == ColumnDef.Type.TEXT || c.type == ColumnDef.Type.TEXTAREA
                        || c.type == ColumnDef.Type.COMBO) {
                    likeParts.add(c.name + " LIKE ?");
                    params.add("%" + keyword + "%");
                }
            }
            if (!likeParts.isEmpty()) {
                sql.append(" WHERE ").append(String.join(" OR ", likeParts));
            }
        }
        try (PreparedStatement ps = conn.prepareStatement(sql.toString())) {
            for (int i = 0; i < params.size(); i++) ps.setString(i + 1, params.get(i));
            ResultSet rs = ps.executeQuery();
            while (rs.next()) {
                Object[] row = new Object[columns.size() + 1];
                for (int i = 0; i < columns.size(); i++) {
                    row[i] = rs.getObject(columns.get(i).name);
                }
                row[columns.size()] = "Delete";
                model.addRow(row);
            }
        } catch (SQLException e) {
            AppLogger.log("loadData(" + tableName + ") error: " + e.getMessage());
            JOptionPane.showMessageDialog(this, "Error loading data:\n" + e.getMessage(), "DB Error", JOptionPane.ERROR_MESSAGE);
        }
    }

    /** Opens the Add/Edit dialog. rowIndex == null -> Add mode, otherwise Edit mode. */
    private void openForm(Integer rowIndex) {
        JDialog dialog = new JDialog((Frame) SwingUtilities.getWindowAncestor(this),
                (rowIndex == null ? "Add " : "Edit ") + tableName, true);
        dialog.setLayout(new BorderLayout());

        JPanel formPanel = new JPanel(new GridBagLayout());
        formPanel.setBorder(new EmptyBorder(10, 10, 10, 10));
        GridBagConstraints gbc = new GridBagConstraints();
        gbc.insets = new Insets(5, 5, 5, 5);
        gbc.fill = GridBagConstraints.HORIZONTAL;

        Map<String, JComponent> fieldMap = new LinkedHashMap<>();
        int y = 0;
        for (ColumnDef col : columns) {
            if (col.autoIncrement && rowIndex == null) continue; // hidden on Add (auto generated)

            gbc.gridx = 0; gbc.gridy = y; gbc.weightx = 0;
            formPanel.add(new JLabel(col.label + ":"), gbc);

            gbc.gridx = 1; gbc.weightx = 1;
            Object existingValue = rowIndex != null ? model.getValueAt(rowIndex, columns.indexOf(col)) : null;
            JComponent field = buildField(col, existingValue);
            if (col.primaryKey) field.setEnabled(false); // PK never editable
            fieldMap.put(col.name, field);
            formPanel.add(field, gbc);
            y++;
        }

        JScrollPane formScroll = new JScrollPane(formPanel);
        dialog.add(formScroll, BorderLayout.CENTER);

        JPanel btnPanel = new JPanel(new FlowLayout(FlowLayout.RIGHT));
        JButton saveBtn = new JButton("Save");
        JButton cancelBtn = new JButton("Cancel");
        btnPanel.add(saveBtn);
        btnPanel.add(cancelBtn);
        dialog.add(btnPanel, BorderLayout.SOUTH);

        cancelBtn.addActionListener(e -> dialog.dispose());
        saveBtn.addActionListener(e -> {
            if (saveRecord(fieldMap, rowIndex)) {
                dialog.dispose();
                loadData(null);
            }
        });

        dialog.setSize(450, Math.min(650, 90 + y * 45));
        dialog.setLocationRelativeTo(this);
        dialog.setVisible(true);
    }

    /** Builds the correct Swing component for a column type. */
    private JComponent buildField(ColumnDef col, Object existingValue) {
        String val = existingValue != null ? existingValue.toString() : "";
        switch (col.type) {
            case PASSWORD: {
                JPasswordField pf = new JPasswordField(val);
                return pf;
            }
            case COMBO: {
                JComboBox<String> combo = new JComboBox<>(col.options);
                if (!val.isEmpty()) combo.setSelectedItem(val);
                return combo;
            }
            case RADIO: {
                JPanel panel = new JPanel(new FlowLayout(FlowLayout.LEFT, 5, 0));
                ButtonGroup group = new ButtonGroup();
                for (String opt : col.options) {
                    JRadioButton rb = new JRadioButton(opt);
                    rb.setActionCommand(opt);
                    if (opt.equalsIgnoreCase(val)) rb.setSelected(true);
                    group.add(rb);
                    panel.add(rb);
                }
                panel.putClientProperty("group", group);
                return panel;
            }
            case CHECKBOX: {
                JCheckBox cb = new JCheckBox("Yes");
                cb.setSelected("Yes".equalsIgnoreCase(val));
                return cb;
            }
            case TEXTAREA: {
                JTextArea ta = new JTextArea(val, 3, 20);
                ta.setLineWrap(true);
                return new JScrollPane(ta);
            }
            case DATE: {
                JSpinner spinner = new JSpinner(new SpinnerDateModel());
                spinner.setEditor(new JSpinner.DateEditor(spinner, "yyyy-MM-dd"));
                if (!val.isEmpty()) {
                    try { spinner.setValue(new SimpleDateFormat("yyyy-MM-dd").parse(val)); }
                    catch (Exception ignored) {}
                }
                return spinner;
            }
            case DATETIME: {
                // Simple text entry for datetime (format: yyyy-MM-dd HH:mm:ss)
                JTextField tf = new JTextField(val.isEmpty() ?
                        new SimpleDateFormat("yyyy-MM-dd HH:mm:ss").format(new java.util.Date()) : val);
                return tf;
            }
            case NUMBER:
            case DECIMAL:
            case TEXT:
            default: {
                return new JTextField(val);
            }
        }
    }

    /** Reads a value back out of a built field. */
    private String readField(ColumnDef col, JComponent comp) {
        switch (col.type) {
            case PASSWORD: return new String(((JPasswordField) comp).getPassword());
            case COMBO: return (String) ((JComboBox<?>) comp).getSelectedItem();
            case RADIO: {
                ButtonGroup group = (ButtonGroup) ((JPanel) comp).getClientProperty("group");
                Enumeration<AbstractButton> e = group.getElements();
                while (e.hasMoreElements()) {
                    AbstractButton b = e.nextElement();
                    if (b.isSelected()) return b.getActionCommand();
                }
                return "";
            }
            case CHECKBOX: return ((JCheckBox) comp).isSelected() ? "Yes" : "No";
            case TEXTAREA: return ((JTextArea) ((JScrollPane) comp).getViewport().getView()).getText();
            case DATE: {
                java.util.Date d = (java.util.Date) ((JSpinner) comp).getValue();
                return new SimpleDateFormat("yyyy-MM-dd").format(d);
            }
            case DATETIME:
            case NUMBER:
            case DECIMAL:
            case TEXT:
            default: return ((JTextField) comp).getText();
        }
    }

    /** Validates + INSERTs or UPDATEs the record. Returns true on success. */
    private boolean saveRecord(Map<String, JComponent> fieldMap, Integer rowIndex) {
        Map<String, String> values = new LinkedHashMap<>();
        for (ColumnDef col : columns) {
            if (!fieldMap.containsKey(col.name)) continue;
            String v = readField(col, fieldMap.get(col.name));
            // ---- Basic validation ----
            if (col.required && Validator.isEmpty(v) && !col.primaryKey) {
                JOptionPane.showMessageDialog(this, col.label + " is required.", "Validation Error", JOptionPane.WARNING_MESSAGE);
                return false;
            }
            if (col.name.toLowerCase().contains("email") && !Validator.isEmpty(v) && !Validator.isValidEmail(v)) {
                JOptionPane.showMessageDialog(this, "Invalid email format.", "Validation Error", JOptionPane.WARNING_MESSAGE);
                return false;
            }
            if ((col.type == ColumnDef.Type.NUMBER) && !Validator.isEmpty(v) && !Validator.isInteger(v)) {
                JOptionPane.showMessageDialog(this, col.label + " must be a number.", "Validation Error", JOptionPane.WARNING_MESSAGE);
                return false;
            }
            if ((col.type == ColumnDef.Type.DECIMAL) && !Validator.isEmpty(v) && !Validator.isDecimal(v)) {
                JOptionPane.showMessageDialog(this, col.label + " must be a decimal number.", "Validation Error", JOptionPane.WARNING_MESSAGE);
                return false;
            }
            values.put(col.name, v);
        }

        try {
            if (rowIndex == null) {
                insertRecord(values);
            } else {
                Object pkVal = null;
                for (ColumnDef col : columns) {
                    if (col.primaryKey) { pkVal = model.getValueAt(rowIndex, columns.indexOf(col)); break; }
                }
                updateRecord(values, pkVal);
            }
            return true;
        } catch (SQLException e) {
            AppLogger.log("save(" + tableName + ") error: " + e.getMessage());
            JOptionPane.showMessageDialog(this, "Database error:\n" + e.getMessage(), "DB Error", JOptionPane.ERROR_MESSAGE);
            return false;
        }
    }

    private void insertRecord(Map<String, String> values) throws SQLException {
        String cols = String.join(",", values.keySet());
        String placeholders = String.join(",", values.keySet().stream().map(k -> "?").toArray(String[]::new));
        String sql = "INSERT INTO " + tableName + " (" + cols + ") VALUES (" + placeholders + ")";
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            int i = 1;
            for (String v : values.values()) ps.setString(i++, v.isEmpty() ? null : v);
            ps.executeUpdate();
            JOptionPane.showMessageDialog(this, tableName + " record added successfully.");
        }
    }

    private void updateRecord(Map<String, String> values, Object pkValue) throws SQLException {
        String pkColName = null;
        for (ColumnDef col : columns) if (col.primaryKey) pkColName = col.name;

        StringBuilder setClause = new StringBuilder();
        for (String k : values.keySet()) setClause.append(k).append("=?,");
        setClause.setLength(setClause.length() - 1);

        String sql = "UPDATE " + tableName + " SET " + setClause + " WHERE " + pkColName + "=?";
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            int i = 1;
            for (String v : values.values()) ps.setString(i++, v.isEmpty() ? null : v);
            ps.setObject(i, pkValue);
            ps.executeUpdate();
            JOptionPane.showMessageDialog(this, tableName + " record updated successfully.");
        }
    }

    private void deleteRecord(int rowIndex) {
        int confirm = JOptionPane.showConfirmDialog(this, "Delete this record?", "Confirm Delete", JOptionPane.YES_NO_OPTION);
        if (confirm != JOptionPane.YES_OPTION) return;

        String pkColName = null;
        Object pkValue = null;
        for (ColumnDef col : columns) {
            if (col.primaryKey) {
                pkColName = col.name;
                pkValue = model.getValueAt(rowIndex, columns.indexOf(col));
            }
        }
        String sql = "DELETE FROM " + tableName + " WHERE " + pkColName + "=?";
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setObject(1, pkValue);
            ps.executeUpdate();
            loadData(null);
        } catch (SQLException e) {
            AppLogger.log("delete(" + tableName + ") error: " + e.getMessage());
            JOptionPane.showMessageDialog(this,
                    "Cannot delete this record (it may be referenced elsewhere):\n" + e.getMessage(),
                    "DB Error", JOptionPane.ERROR_MESSAGE);
        }
    }

    /* --------- Button rendered/edited INSIDE the JTable's last column --------- */
    class ButtonRenderer extends JButton implements TableCellRenderer {
        public ButtonRenderer() { setText("Delete"); }
        public Component getTableCellRendererComponent(JTable table, Object value, boolean isSelected,
                                                       boolean hasFocus, int row, int column) {
            return this;
        }
    }

    class ButtonEditor extends DefaultCellEditor {
        private final JButton button = new JButton("Delete");
        private int currentRow;
        public ButtonEditor() {
            super(new JCheckBox());
            button.addActionListener(e -> {
                fireEditingStopped();
                deleteRecord(currentRow);
            });
        }
        public Component getTableCellEditorComponent(JTable table, Object value, boolean isSelected, int row, int column) {
            currentRow = row;
            return button;
        }
        public Object getCellEditorValue() { return "Delete"; }
    }
}

/* =================================================================================
 *  LOGIN FRAME
 * ================================================================================= */
class LoginFrame extends JFrame {

    public LoginFrame() {
        setTitle("RescuePulse Management System - Login");
        setSize(420, 320);
        setLocationRelativeTo(null);
        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        setResizable(false);

        // ---- File menu (required on every screen) ----
        JMenuBar menuBar = new JMenuBar();
        JMenu fileMenu = new JMenu("File");
        JMenuItem exitItem = new JMenuItem("Exit");
        exitItem.addActionListener(e -> System.exit(0));
        fileMenu.add(exitItem);
        menuBar.add(fileMenu);
        setJMenuBar(menuBar);

        JPanel panel = new JPanel(new GridBagLayout());
        panel.setBorder(new EmptyBorder(20, 20, 20, 20));
        GridBagConstraints gbc = new GridBagConstraints();
        gbc.insets = new Insets(8, 8, 8, 8);
        gbc.fill = GridBagConstraints.HORIZONTAL;

        JLabel title = new JLabel("RescuePulse Login", JLabel.CENTER);
        title.setFont(new Font("SansSerif", Font.BOLD, 18));
        gbc.gridx = 0; gbc.gridy = 0; gbc.gridwidth = 2;
        panel.add(title, gbc);

        gbc.gridwidth = 1;
        gbc.gridx = 0; gbc.gridy = 1;
        panel.add(new JLabel("Email:"), gbc);
        JTextField emailField = new JTextField(15);
        gbc.gridx = 1;
        panel.add(emailField, gbc);

        gbc.gridx = 0; gbc.gridy = 2;
        panel.add(new JLabel("Password:"), gbc);
        JPasswordField passField = new JPasswordField(15);
        gbc.gridx = 1;
        panel.add(passField, gbc);

        JButton loginBtn = new JButton("Login");
        gbc.gridx = 0; gbc.gridy = 3; gbc.gridwidth = 2;
        panel.add(loginBtn, gbc);

        JLabel hint = new JLabel("<html><i>Sample: ali@mail.com / 123 (Admin)</i></html>", JLabel.CENTER);
        gbc.gridy = 4;
        panel.add(hint, gbc);

        add(panel);

        loginBtn.addActionListener(e -> {
            String email = emailField.getText().trim();
            String pass = new String(passField.getPassword());
            if (Validator.isEmpty(email) || Validator.isEmpty(pass)) {
                JOptionPane.showMessageDialog(this, "Please enter both email and password.", "Validation Error", JOptionPane.WARNING_MESSAGE);
                return;
            }
            String role = tryLogin(email, pass);
            if (role != null) {
                JOptionPane.showMessageDialog(this, "Login successful! Role: " + role);
                new DashboardFrame(role, email).setVisible(true);
                dispose();
            } else {
                JOptionPane.showMessageDialog(this, "Invalid email or password.", "Login Failed", JOptionPane.ERROR_MESSAGE);
            }
        });
    }

    /** Returns the user's Role if login succeeds, otherwise null. */
    private String tryLogin(String email, String password) {
        Connection conn = DBConnection.getConnection();
        if (conn == null) return null;
        String sql = "SELECT Role FROM Users WHERE Email=? AND Password=? AND Status='Active'";
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, email);
            ps.setString(2, password);
            ResultSet rs = ps.executeQuery();
            if (rs.next()) return rs.getString("Role");
        } catch (SQLException e) {
            AppLogger.log("Login error: " + e.getMessage());
            JOptionPane.showMessageDialog(this, "Login error:\n" + e.getMessage(), "DB Error", JOptionPane.ERROR_MESSAGE);
        }
        return null;
    }
}

/* =================================================================================
 *  DASHBOARD FRAME -> JTabbedPane with one CrudPanel per table
 * ================================================================================= */
class DashboardFrame extends JFrame {

    public DashboardFrame(String role, String email) {
        setTitle("RescuePulse Management Dashboard - [" + role + "] " + email);
        setSize(1100, 650);
        setLocationRelativeTo(null);
        setDefaultCloseOperation(JFrame.DISPOSE_ON_CLOSE);

        // ---- File menu ----
        JMenuBar menuBar = new JMenuBar();
        JMenu fileMenu = new JMenu("File");
        JMenuItem logoutItem = new JMenuItem("Logout");
        JMenuItem exitItem = new JMenuItem("Exit");
        logoutItem.addActionListener(e -> {
            dispose();
            new LoginFrame().setVisible(true);
        });
        exitItem.addActionListener(e -> System.exit(0));
        fileMenu.add(logoutItem);
        fileMenu.addSeparator();
        fileMenu.add(exitItem);
        menuBar.add(fileMenu);
        setJMenuBar(menuBar);

        JTabbedPane tabs = new JTabbedPane();

        tabs.addTab("Patients", new CrudPanel("Patients", patientColumns()));
        tabs.addTab("Emergency Requests", new CrudPanel("EmergencyRequests", emergencyColumns()));
        tabs.addTab("Ambulances", new CrudPanel("Ambulances", ambulanceColumns()));
        tabs.addTab("Drivers", new CrudPanel("Drivers", driverColumns()));
        tabs.addTab("Drones", new CrudPanel("Drones", droneColumns()));
        tabs.addTab("Rescue Teams", new CrudPanel("RescueTeams", teamColumns()));
        tabs.addTab("First Aid Kits", new CrudPanel("FirstAidKits", kitColumns()));
        tabs.addTab("Hospitals", new CrudPanel("Hospitals", hospitalColumns()));
        tabs.addTab("Locations", new CrudPanel("Locations", locationColumns()));
        tabs.addTab("Payments", new CrudPanel("Payments", paymentColumns()));
        tabs.addTab("Notifications", new CrudPanel("Notifications", notificationColumns()));
        tabs.addTab("Assignments", new CrudPanel("Assignments", assignmentColumns()));
        tabs.addTab("Users", new CrudPanel("Users", userColumns()));

        add(tabs);
    }

    /* ---------------- Column definitions matching the real SQL schema ---------------- */

    private List<ColumnDef> userColumns() {
        return Arrays.asList(
                ColumnDef.pk("UserID", "User ID"),
                new ColumnDef("FullName", "Full Name", ColumnDef.Type.TEXT),
                new ColumnDef("Email", "Email", ColumnDef.Type.TEXT),
                new ColumnDef("Password", "Password", ColumnDef.Type.PASSWORD),
                new ColumnDef("Role", "Role", ColumnDef.Type.COMBO,
                        new String[]{"Admin", "Operator", "Doctor", "Patient", "Driver"}),
                new ColumnDef("Phone", "Phone", ColumnDef.Type.TEXT),
                new ColumnDef("Status", "Status", ColumnDef.Type.COMBO, new String[]{"Active", "Inactive"}),
                new ColumnDef("CreatedAt", "Created At", ColumnDef.Type.DATE)
        );
    }

    private List<ColumnDef> patientColumns() {
        return Arrays.asList(
                ColumnDef.pk("PatientID", "Patient ID"),
                new ColumnDef("UserID", "User ID", ColumnDef.Type.NUMBER),
                new ColumnDef("FullName", "Full Name", ColumnDef.Type.TEXT),
                new ColumnDef("Age", "Age", ColumnDef.Type.NUMBER),
                new ColumnDef("Gender", "Gender", ColumnDef.Type.RADIO, new String[]{"Male", "Female"}),
                new ColumnDef("BloodGroup", "Blood Group", ColumnDef.Type.COMBO,
                        new String[]{"A+", "A-", "B+", "B-", "AB+", "AB-", "O+", "O-"}),
                new ColumnDef("ContactNo", "Contact No", ColumnDef.Type.TEXT),
                new ColumnDef("Address", "Address", ColumnDef.Type.TEXTAREA)
        );
    }

    private List<ColumnDef> emergencyColumns() {
        return Arrays.asList(
                ColumnDef.pk("RequestID", "Request ID"),
                new ColumnDef("PatientID", "Patient ID", ColumnDef.Type.NUMBER),
                new ColumnDef("LocationID", "Location ID", ColumnDef.Type.NUMBER),
                new ColumnDef("EmergencyType", "Emergency Type", ColumnDef.Type.COMBO,
                        new String[]{"Road Accident", "Heart Attack", "Fire Incident", "Stroke", "Building Collapse", "Other"}),
                new ColumnDef("PriorityLevel", "Priority Level", ColumnDef.Type.COMBO,
                        new String[]{"Low", "Medium", "High", "Critical"}),
                new ColumnDef("RequestTime", "Request Time", ColumnDef.Type.DATETIME),
                new ColumnDef("Status", "Status", ColumnDef.Type.COMBO,
                        new String[]{"Pending", "Assigned", "In Progress", "Completed"}),
                new ColumnDef("Notes", "Notes", ColumnDef.Type.TEXTAREA)
        );
    }

    private List<ColumnDef> ambulanceColumns() {
        return Arrays.asList(
                ColumnDef.pk("AmbulanceID", "Ambulance ID"),
                new ColumnDef("VehicleNo", "Vehicle No", ColumnDef.Type.TEXT),
                new ColumnDef("DriverID", "Driver ID", ColumnDef.Type.NUMBER),
                new ColumnDef("HospitalID", "Hospital ID", ColumnDef.Type.NUMBER),
                new ColumnDef("CurrentLocation", "Current Location", ColumnDef.Type.TEXT),
                new ColumnDef("Status", "Status", ColumnDef.Type.COMBO,
                        new String[]{"Available", "On Duty", "Maintenance"}),
                new ColumnDef("Capacity", "Capacity", ColumnDef.Type.NUMBER),
                new ColumnDef("Model", "Model", ColumnDef.Type.TEXT)
        );
    }

    private List<ColumnDef> driverColumns() {
        return Arrays.asList(
                ColumnDef.pk("DriverID", "Driver ID"),
                new ColumnDef("FullName", "Full Name", ColumnDef.Type.TEXT),
                new ColumnDef("LicenseNo", "License No", ColumnDef.Type.TEXT),
                new ColumnDef("Phone", "Phone", ColumnDef.Type.TEXT),
                new ColumnDef("ExperienceYears", "Experience (Years)", ColumnDef.Type.NUMBER),
                new ColumnDef("ShiftTime", "Shift Time", ColumnDef.Type.COMBO,
                        new String[]{"Morning", "Evening", "Night"}),
                new ColumnDef("Status", "Status", ColumnDef.Type.COMBO, new String[]{"Active", "Inactive"})
        );
    }

    private List<ColumnDef> droneColumns() {
        return Arrays.asList(
                ColumnDef.pk("DroneID", "Drone ID"),
                new ColumnDef("DroneCode", "Drone Code", ColumnDef.Type.TEXT),
                new ColumnDef("Model", "Model", ColumnDef.Type.TEXT),
                new ColumnDef("BatteryLevel", "Battery Level (%)", ColumnDef.Type.NUMBER),
                new ColumnDef("PayloadCapacity", "Payload Capacity (kg)", ColumnDef.Type.DECIMAL),
                new ColumnDef("Status", "Status", ColumnDef.Type.COMBO,
                        new String[]{"Available", "On Mission", "Charging", "Maintenance"}),
                new ColumnDef("CurrentLocation", "Current Location", ColumnDef.Type.TEXT),
                new ColumnDef("HospitalID", "Hospital ID", ColumnDef.Type.NUMBER)
        );
    }

    private List<ColumnDef> teamColumns() {
        return Arrays.asList(
                ColumnDef.pk("TeamID", "Team ID"),
                new ColumnDef("TeamName", "Team Name", ColumnDef.Type.TEXT),
                new ColumnDef("LeaderName", "Leader Name", ColumnDef.Type.TEXT),
                new ColumnDef("Members", "Members", ColumnDef.Type.NUMBER),
                new ColumnDef("Specialization", "Specialization", ColumnDef.Type.TEXT),
                new ColumnDef("Phone", "Phone", ColumnDef.Type.TEXT),
                new ColumnDef("Status", "Status", ColumnDef.Type.COMBO,
                        new String[]{"Available", "On Duty", "Busy"}),
                new ColumnDef("HospitalID", "Hospital ID", ColumnDef.Type.NUMBER)
        );
    }

    private List<ColumnDef> kitColumns() {
        return Arrays.asList(
                ColumnDef.pk("KitID", "Kit ID"),
                new ColumnDef("KitCode", "Kit Code", ColumnDef.Type.TEXT),
                new ColumnDef("KitType", "Kit Type", ColumnDef.Type.TEXT),
                new ColumnDef("ExpiryDate", "Expiry Date", ColumnDef.Type.DATE),
                new ColumnDef("Quantity", "Quantity", ColumnDef.Type.NUMBER),
                new ColumnDef("AssignedDrone", "Assigned Drone ID", ColumnDef.Type.NUMBER),
                new ColumnDef("Status", "Status", ColumnDef.Type.COMBO, new String[]{"Available", "In Use"}),
                new ColumnDef("Supplier", "Supplier", ColumnDef.Type.TEXT)
        );
    }

    private List<ColumnDef> hospitalColumns() {
        return Arrays.asList(
                ColumnDef.pk("HospitalID", "Hospital ID"),
                new ColumnDef("HospitalName", "Hospital Name", ColumnDef.Type.TEXT),
                new ColumnDef("LocationID", "Location ID", ColumnDef.Type.NUMBER),
                new ColumnDef("Phone", "Phone", ColumnDef.Type.TEXT),
                new ColumnDef("Capacity", "Capacity", ColumnDef.Type.NUMBER),
                new ColumnDef("EmergencyWard", "Emergency Ward", ColumnDef.Type.COMBO,
                        new String[]{"Available", "Busy"}),
                new ColumnDef("Status", "Status", ColumnDef.Type.COMBO, new String[]{"Active", "Inactive"}),
                new ColumnDef("Email", "Email", ColumnDef.Type.TEXT)
        );
    }

    private List<ColumnDef> locationColumns() {
        return Arrays.asList(
                ColumnDef.pk("LocationID", "Location ID"),
                new ColumnDef("AreaName", "Area Name", ColumnDef.Type.TEXT),
                new ColumnDef("City", "City", ColumnDef.Type.TEXT),
                new ColumnDef("Province", "Province", ColumnDef.Type.TEXT),
                new ColumnDef("Latitude", "Latitude", ColumnDef.Type.DECIMAL),
                new ColumnDef("Longitude", "Longitude", ColumnDef.Type.DECIMAL),
                new ColumnDef("Landmark", "Landmark", ColumnDef.Type.TEXT),
                new ColumnDef("ZipCode", "Zip Code", ColumnDef.Type.TEXT)
        );
    }

    private List<ColumnDef> paymentColumns() {
        return Arrays.asList(
                ColumnDef.pk("PaymentID", "Payment ID"),
                new ColumnDef("PatientID", "Patient ID", ColumnDef.Type.NUMBER),
                new ColumnDef("Amount", "Amount", ColumnDef.Type.DECIMAL),
                new ColumnDef("PaymentMethod", "Payment Method", ColumnDef.Type.COMBO,
                        new String[]{"Cash", "Credit Card", "JazzCash", "EasyPaisa", "Bank Transfer"}),
                new ColumnDef("PaymentDate", "Payment Date", ColumnDef.Type.DATE),
                new ColumnDef("PaymentStatus", "Payment Status", ColumnDef.Type.COMBO,
                        new String[]{"Paid", "Pending"}),
                new ColumnDef("TransactionID", "Transaction ID", ColumnDef.Type.TEXT),
                new ColumnDef("Remarks", "Remarks", ColumnDef.Type.TEXTAREA)
        );
    }

    private List<ColumnDef> notificationColumns() {
        return Arrays.asList(
                ColumnDef.pk("NotificationID", "Notification ID"),
                new ColumnDef("UserID", "User ID", ColumnDef.Type.NUMBER),
                new ColumnDef("Title", "Title", ColumnDef.Type.TEXT),
                new ColumnDef("Message", "Message", ColumnDef.Type.TEXTAREA),
                new ColumnDef("SentTime", "Sent Time", ColumnDef.Type.DATETIME),
                new ColumnDef("NotificationType", "Notification Type", ColumnDef.Type.COMBO,
                        new String[]{"Alert", "Update", "Information", "Payment", "Completion"}),
                new ColumnDef("IsRead", "Is Read", ColumnDef.Type.CHECKBOX),
                new ColumnDef("Status", "Status", ColumnDef.Type.COMBO, new String[]{"Sent", "Pending"})
        );
    }

    private List<ColumnDef> assignmentColumns() {
        return Arrays.asList(
                ColumnDef.pk("AssignmentID", "Assignment ID"),
                new ColumnDef("RequestID", "Request ID", ColumnDef.Type.NUMBER),
                new ColumnDef("AmbulanceID", "Ambulance ID", ColumnDef.Type.NUMBER),
                new ColumnDef("DroneID", "Drone ID", ColumnDef.Type.NUMBER),
                new ColumnDef("TeamID", "Team ID", ColumnDef.Type.NUMBER),
                new ColumnDef("AssignedTime", "Assigned Time", ColumnDef.Type.DATETIME),
                new ColumnDef("CompletionTime", "Completion Time", ColumnDef.Type.DATETIME),
                new ColumnDef("Status", "Status", ColumnDef.Type.COMBO,
                        new String[]{"Pending", "Assigned", "In Progress", "On Going", "Completed"})
        );
    }
}
