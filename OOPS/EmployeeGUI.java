package OOPS;


import javax.swing.*;
import java.awt.*;
import java.awt.event.ActionEvent;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

public class EmployeeGUI extends JFrame {
    private static final Color DISABLED_BUTTON_BACKGROUND = new Color(203, 210, 218);
    private static final Color DISABLED_BUTTON_FOREGROUND = new Color(91, 104, 117);

    private JTextField nameField, ageField, salaryField;
    private JComboBox<String> departmentCombo;
    private JComboBox<String> departmentFilter;
    private JTextField searchField;
    private JPanel cardsPanel;
    private JButton deleteBtn;
    private final EmployeeDAO dao = new EmployeeDAO();
    private final List<Employee> employees = new ArrayList<>();
    private int selectedEmployeeId = -1;
    private JPanel selectedCard;

    public static void main(String[] args) {
        SwingUtilities.invokeLater(() -> new EmployeeGUI());
    }

    public EmployeeGUI() {
        setTitle("ZenithHR: Employee Management System");
        setSize(1000, 650);
        setDefaultCloseOperation(EXIT_ON_CLOSE);
        setLayout(new BorderLayout(12, 12));
        getContentPane().setBackground(new Color(244, 247, 251));
        searchField = new JTextField(20);

        // --- Header ---
        JLabel title = new JLabel("ZenithHR - Talent Management", JLabel.CENTER);
        title.setFont(new Font("Arial", Font.BOLD, 24));
        title.setOpaque(true);
        title.setBackground(new Color(36, 76, 120));
        title.setForeground(Color.WHITE);
        title.setBorder(BorderFactory.createEmptyBorder(18, 12, 18, 12));

        // --- Input Panel ---
        JPanel inputPanel = new JPanel(new GridLayout(5, 2, 10, 10));
        inputPanel.setBorder(BorderFactory.createEmptyBorder(20, 20, 20, 20));
        inputPanel.setBackground(new Color(244, 247, 251));
        inputPanel.add(new JLabel("Name:"));
        nameField = new JTextField();
        inputPanel.add(nameField);
        inputPanel.add(new JLabel("Age:"));
        ageField = new JTextField();
        inputPanel.add(ageField);
        inputPanel.add(new JLabel("Salary:"));
        salaryField = new JTextField();
        inputPanel.add(salaryField);
        inputPanel.add(new JLabel("Department:"));
        departmentCombo = new JComboBox<>(new String[]{"HR", "IT", "Sales", "Finance", "Marketing"});
        inputPanel.add(departmentCombo);

        JButton addBtn = new JButton("Add Employee");
        styleActionButton(addBtn, new Color(39, 130, 91), new Color(33, 112, 79), new Color(27, 95, 67));
        addBtn.addActionListener(e -> handleAddEmployee());
        inputPanel.add(addBtn);

        JPanel topPanel = new JPanel(new FlowLayout(FlowLayout.LEFT, 10, 10));
        topPanel.setBackground(new Color(244, 247, 251));
        topPanel.add(new JLabel("Search:"));
        topPanel.add(searchField);
        departmentFilter = new JComboBox<>(new String[]{"All Departments", "HR", "IT", "Sales", "Finance", "Marketing"});
        topPanel.add(new JLabel("Department:"));
        topPanel.add(departmentFilter);
        JPanel northPanel = new JPanel(new BorderLayout());
        northPanel.add(title, BorderLayout.NORTH);
        northPanel.add(topPanel, BorderLayout.SOUTH);

        add(northPanel, BorderLayout.NORTH);

        add(inputPanel, BorderLayout.WEST);

        // --- Employee Cards ---
        cardsPanel = new JPanel();
        cardsPanel.setLayout(new BoxLayout(cardsPanel, BoxLayout.Y_AXIS));
        cardsPanel.setBackground(new Color(244, 247, 251));
        cardsPanel.setBorder(BorderFactory.createEmptyBorder(16, 16, 16, 16));
        JScrollPane cardsScrollPane = new JScrollPane(cardsPanel);
        cardsScrollPane.setBorder(BorderFactory.createEmptyBorder());
        cardsScrollPane.getViewport().setBackground(new Color(244, 247, 251));
        add(cardsScrollPane, BorderLayout.CENTER);

        // --- Bottom Panel (Actions) ---
        JPanel actionPanel = new JPanel(new FlowLayout(FlowLayout.RIGHT, 10, 10));
        actionPanel.setBackground(new Color(244, 247, 251));
        JButton viewBtn = new JButton("Refresh List");
        styleActionButton(viewBtn, new Color(77, 95, 116), new Color(61, 77, 96), new Color(49, 63, 79));
        deleteBtn = new JButton("Delete Selected");
        deleteBtn.setEnabled(false);
        styleActionButton(deleteBtn, new Color(183, 56, 56), new Color(158, 42, 42), new Color(136, 35, 35));

        viewBtn.addActionListener(e -> loadData());
        deleteBtn.addActionListener(e -> handleDelete());

        actionPanel.add(viewBtn);
        actionPanel.add(deleteBtn);
        add(actionPanel, BorderLayout.SOUTH);

        searchField.getDocument().addDocumentListener(new javax.swing.event.DocumentListener() {
            public void insertUpdate(javax.swing.event.DocumentEvent e) {
                renderEmployeeCards();
            }

            public void removeUpdate(javax.swing.event.DocumentEvent e) {
                renderEmployeeCards();
            }

            public void changedUpdate(javax.swing.event.DocumentEvent e) {
                renderEmployeeCards();
            }
        });

        departmentFilter.addActionListener(e -> loadData());
        loadData();
        setVisible(true);
    }

    private void handleAddEmployee() {
        try {
            String name = nameField.getText();
            int age = Integer.parseInt(ageField.getText());
            double salary = Double.parseDouble(salaryField.getText());
            String department = (String) departmentCombo.getSelectedItem();

            if (name.isEmpty() || salary <= 0 || department == null) {
                JOptionPane.showMessageDialog(this, "Valid Name, Department, and Positive Salary required!");
                return;
            }

            if (dao.addEmployee(new Employee(name, age, salary, department))) {
                JOptionPane.showMessageDialog(this, "Success!");
                loadData();
            }
        } catch (Exception ex) {
            JOptionPane.showMessageDialog(this, "Error: " + ex.getMessage());
        }
    }

    private void loadData() {
        try {
            String selectedDepartment = (String) departmentFilter.getSelectedItem();
            employees.clear();
            employees.addAll(dao.getEmployeesByDepartment(
                selectedDepartment == null ? "All Departments" : selectedDepartment));
            renderEmployeeCards();
        } catch (Exception ex) {
            employees.clear();
            renderEmployeeCards();
            ex.printStackTrace();
        }
    }

    private void renderEmployeeCards() {
        if (cardsPanel == null) {
            return;
        }

        cardsPanel.removeAll();
        selectedEmployeeId = -1;
        selectedCard = null;
        deleteBtn.setEnabled(false);
        ButtonGroup selectionGroup = new ButtonGroup();
        String query = searchField.getText().trim().toLowerCase(Locale.ROOT);
        int visibleCount = 0;

        for (Employee employee : employees) {
            if (matchesSearch(employee, query)) {
                cardsPanel.add(createEmployeeCard(employee, selectionGroup));
                cardsPanel.add(Box.createVerticalStrut(12));
                visibleCount++;
            }
        }

        if (visibleCount == 0) {
            JLabel emptyLabel = new JLabel("No employees found.");
            emptyLabel.setForeground(new Color(103, 116, 132));
            emptyLabel.setFont(new Font("Arial", Font.PLAIN, 15));
            emptyLabel.setAlignmentX(Component.LEFT_ALIGNMENT);
            cardsPanel.add(emptyLabel);
        }

        cardsPanel.revalidate();
        cardsPanel.repaint();
    }

    private boolean matchesSearch(Employee employee, String query) {
        if (query.isEmpty()) {
            return true;
        }

        String searchableText = employee.getId() + " " + employee.getName() + " "
            + employee.getAge() + " " + employee.getSalary() + " " + employee.getDepartment();
        return searchableText.toLowerCase(Locale.ROOT).contains(query);
    }

    private JPanel createEmployeeCard(Employee employee, ButtonGroup selectionGroup) {
        JPanel card = new JPanel(new BorderLayout(12, 0));
        card.setBackground(Color.WHITE);
        card.setBorder(BorderFactory.createCompoundBorder(
            BorderFactory.createLineBorder(new Color(221, 228, 236)),
            BorderFactory.createEmptyBorder(14, 16, 14, 16)));
        card.setAlignmentX(Component.LEFT_ALIGNMENT);
        card.setPreferredSize(new Dimension(640, 104));
        card.setMaximumSize(new Dimension(Integer.MAX_VALUE, 104));

        JRadioButton selectButton = new JRadioButton();
        selectButton.setBackground(Color.WHITE);
        selectButton.setToolTipText("Select this employee to delete");
        selectButton.getAccessibleContext().setAccessibleName("Select " + employee.getName());
        selectionGroup.add(selectButton);
        selectButton.addActionListener((ActionEvent e) -> {
            selectedEmployeeId = employee.getId();
            if (selectedCard != null) {
                selectedCard.setBorder(BorderFactory.createCompoundBorder(
                    BorderFactory.createLineBorder(new Color(221, 228, 236)),
                    BorderFactory.createEmptyBorder(14, 16, 14, 16)));
            }
            selectedCard = card;
            card.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(new Color(48, 112, 173), 2),
                BorderFactory.createEmptyBorder(13, 15, 13, 15)));
            deleteBtn.setEnabled(true);
        });
        card.add(selectButton, BorderLayout.WEST);

        JPanel details = new JPanel(new BorderLayout(4, 8));
        details.setBackground(Color.WHITE);

        JPanel heading = new JPanel(new BorderLayout(10, 0));
        heading.setBackground(Color.WHITE);
        JLabel nameLabel = new JLabel(employee.getName());
        nameLabel.setFont(new Font("Arial", Font.BOLD, 17));
        nameLabel.setForeground(new Color(38, 55, 74));
        JLabel departmentLabel = new JLabel(employee.getDepartment());
        departmentLabel.setFont(new Font("Arial", Font.BOLD, 12));
        departmentLabel.setForeground(new Color(36, 92, 145));
        heading.add(nameLabel, BorderLayout.WEST);
        heading.add(departmentLabel, BorderLayout.EAST);

        JPanel employeeDetails = new JPanel(new FlowLayout(FlowLayout.LEFT, 0, 2));
        employeeDetails.setBackground(Color.WHITE);
        JLabel idLabel = new JLabel("ID " + employee.getId());
        idLabel.setForeground(new Color(103, 116, 132));
        JLabel ageLabel = new JLabel("Age: " + employee.getAge());
        ageLabel.setForeground(new Color(74, 88, 104));
        JLabel salaryLabel = new JLabel(String.format(Locale.ROOT, "Salary: %.2f", employee.getSalary()));
        salaryLabel.setForeground(new Color(74, 88, 104));
        employeeDetails.add(idLabel);
        employeeDetails.add(Box.createHorizontalStrut(20));
        employeeDetails.add(ageLabel);
        employeeDetails.add(Box.createHorizontalStrut(20));
        employeeDetails.add(salaryLabel);

        details.add(heading, BorderLayout.NORTH);
        details.add(employeeDetails, BorderLayout.CENTER);
        card.add(details, BorderLayout.CENTER);
        return card;
    }

    private void handleDelete() {
        if (selectedEmployeeId != -1) {
            try {
                dao.deleteEmployee(selectedEmployeeId);
                loadData();
            } catch (Exception ex) {
                ex.printStackTrace();
            }
        }
    }

    private static void styleActionButton(JButton button, Color baseColor, Color hoverColor, Color pressedColor) {
        button.setOpaque(true);
        button.setContentAreaFilled(true);
        button.setRolloverEnabled(true);
        button.setFont(button.getFont().deriveFont(Font.BOLD, 14f));
        button.setMargin(new Insets(10, 16, 10, 16));
        button.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        button.getModel().addChangeListener(event ->
            updateActionButtonColor(button, baseColor, hoverColor, pressedColor));
        updateActionButtonColor(button, baseColor, hoverColor, pressedColor);
    }

    private static void updateActionButtonColor(
        JButton button, Color baseColor, Color hoverColor, Color pressedColor) {
        ButtonModel model = button.getModel();
        if (!button.isEnabled()) {
            button.setBackground(DISABLED_BUTTON_BACKGROUND);
            button.setForeground(DISABLED_BUTTON_FOREGROUND);
        } else {
            button.setForeground(Color.WHITE);
            if (model.isPressed() && model.isArmed()) {
                button.setBackground(pressedColor);
            } else if (model.isRollover()) {
                button.setBackground(hoverColor);
            } else {
                button.setBackground(baseColor);
            }
        }
    }
}
