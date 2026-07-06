package attendance.client;

import attendance.model.StudentAttendance;
import attendance.util.Constants;

import javax.swing.*;
import javax.swing.border.EmptyBorder;
import javax.swing.border.MatteBorder;
import java.awt.*;
import java.awt.event.WindowAdapter;
import java.awt.event.WindowEvent;
import java.util.List;
import java.util.concurrent.ExecutionException;

/**
 * Faculty client window.
 *
 * Every button that triggers an RMI call uses a SwingWorker:
 *   - doInBackground() runs the remote call on a background thread so the
 *     EDT (and therefore the UI) never blocks.
 *   - done() runs on the EDT and updates the output area with the result
 *     or a descriptive error message.
 *
 * Run this class to launch a client:
 *   java attendance.client.ClientGUI
 *
 * Multiple instances of this class can run simultaneously to demonstrate
 * concurrent access to the shared server-side database.
 */
public class ClientGUI extends JFrame {

    // -----------------------------------------------------------------------
    // Color palette — matches the server GUI
    // -----------------------------------------------------------------------
    private static final Color BG_MAIN      = new Color(20,  20,  38);
    private static final Color BG_PANEL     = new Color(30,  30,  55);
    private static final Color BG_INPUT     = new Color(38,  38,  68);
    private static final Color BG_OUTPUT    = new Color(10,  10,  22);
    private static final Color FG_MAIN      = new Color(220, 220, 240);
    private static final Color FG_DIM       = new Color(150, 150, 195);
    private static final Color FG_FIELD     = new Color(200, 200, 230);
    private static final Color COLOR_GREEN  = new Color(80,  210, 120);
    private static final Color COLOR_YELLOW = new Color(210, 185, 60);
    private static final Color COLOR_RED    = new Color(240, 80,  80);
    private static final Color ACCENT       = new Color(100, 180, 255);
    private static final Color OUTPUT_FG    = new Color(200, 235, 200);

    // -----------------------------------------------------------------------
    // Fonts
    // -----------------------------------------------------------------------
    private static final Font FONT_TITLE  = new Font("Segoe UI", Font.BOLD,  18);
    private static final Font FONT_LABEL  = new Font("Segoe UI", Font.BOLD,  13);
    private static final Font FONT_PLAIN  = new Font("Segoe UI", Font.PLAIN, 13);
    private static final Font FONT_FIELD  = new Font("Segoe UI", Font.PLAIN, 13);
    private static final Font FONT_MONO   = new Font("Consolas", Font.PLAIN, 12);
    private static final Font FONT_BUTTON = new Font("Segoe UI", Font.BOLD,  12);
    private static final Font FONT_STATUS = new Font("Segoe UI", Font.BOLD,  12);
    private static final Font FONT_SMALL  = new Font("Segoe UI", Font.PLAIN, 11);

    // -----------------------------------------------------------------------
    // Shared client instance
    // -----------------------------------------------------------------------
    private final AttendanceClient client;

    // -----------------------------------------------------------------------
    // Input components
    // -----------------------------------------------------------------------
    private JTextField          serverIpField;
    private JTextField          studentIdField;
    private JComboBox<String>   statusCombo;

    // -----------------------------------------------------------------------
    // Output and status
    // -----------------------------------------------------------------------
    private JTextArea outputArea;
    private JLabel    connectionStatusLabel;

    // -----------------------------------------------------------------------
    // Buttons
    // -----------------------------------------------------------------------
    private JButton connectButton;
    private JButton markAttendanceButton;
    private JButton historyButton;
    private JButton percentageButton;
    private JButton viewAllButton;
    private JButton clearButton;
    private JButton exitButton;

    // -----------------------------------------------------------------------
    // Entry point
    // -----------------------------------------------------------------------

    public static void main(String[] args) {
        SwingUtilities.invokeLater(() -> new ClientGUI().setVisible(true));
    }

    // -----------------------------------------------------------------------
    // Constructor
    // -----------------------------------------------------------------------

    public ClientGUI() {
        super(Constants.CLIENT_TITLE);
        this.client = new AttendanceClient();
        buildUI();
        setDefaultCloseOperation(JFrame.DO_NOTHING_ON_CLOSE);
        addWindowListener(new WindowAdapter() {
            @Override
            public void windowClosing(WindowEvent e) {
                exitApplication();
            }
        });
        setMinimumSize(new Dimension(880, 680));
        setPreferredSize(new Dimension(1020, 780));
        pack();
        setLocationRelativeTo(null);

        // Action buttons are disabled until the user connects.
        setActionButtonsEnabled(false);
    }

    // -----------------------------------------------------------------------
    // UI Construction
    // -----------------------------------------------------------------------

    private void buildUI() {
        getContentPane().setBackground(BG_MAIN);
        setLayout(new BorderLayout());
        add(buildNorthPanel(),   BorderLayout.NORTH);
        add(buildCenterPanel(),  BorderLayout.CENTER);
        add(buildStatusBar(),    BorderLayout.SOUTH);
    }

    /** Title + connection panel at the top. */
    private JPanel buildNorthPanel() {
        JPanel north = new JPanel();
        north.setLayout(new BoxLayout(north, BoxLayout.Y_AXIS));
        north.setBackground(BG_PANEL);
        north.setBorder(BorderFactory.createCompoundBorder(
            new MatteBorder(0, 0, 2, 0, new Color(60, 60, 110)),
            new EmptyBorder(16, 24, 14, 24)
        ));

        // App title
        JLabel titleLabel = new JLabel(Constants.APP_TITLE, SwingConstants.CENTER);
        titleLabel.setFont(FONT_TITLE);
        titleLabel.setForeground(ACCENT);
        titleLabel.setAlignmentX(Component.CENTER_ALIGNMENT);
        north.add(titleLabel);

        north.add(Box.createVerticalStrut(4));

        // University + course
        JLabel subLabel = new JLabel(
            Constants.UNIVERSITY_NAME + "   ·   " + Constants.COURSE_CODE,
            SwingConstants.CENTER);
        subLabel.setFont(FONT_PLAIN);
        subLabel.setForeground(FG_DIM);
        subLabel.setAlignmentX(Component.CENTER_ALIGNMENT);
        north.add(subLabel);

        north.add(Box.createVerticalStrut(16));
        north.add(buildConnectionPanel());

        return north;
    }

    /** Server IP field + Connect button + connection status indicator. */
    private JPanel buildConnectionPanel() {
        JPanel panel = new JPanel(new FlowLayout(FlowLayout.CENTER, 12, 0));
        panel.setBackground(BG_PANEL);

        serverIpField = makeTextField(14);
        serverIpField.setText(Constants.DEFAULT_SERVER_HOST);

        connectButton = makeButton("  Connect  ", new Color(40, 100, 180), Color.WHITE);
        connectButton.addActionListener(e -> doConnect());

        connectionStatusLabel = new JLabel("● Not Connected");
        connectionStatusLabel.setFont(FONT_STATUS);
        connectionStatusLabel.setForeground(COLOR_RED);

        panel.add(makeLabel("Server IP :"));
        panel.add(serverIpField);
        panel.add(Box.createHorizontalStrut(8));
        panel.add(connectButton);
        panel.add(Box.createHorizontalStrut(24));
        panel.add(connectionStatusLabel);
        return panel;
    }

    /** Main content: student input row + action buttons + output area. */
    private JPanel buildCenterPanel() {
        JPanel center = new JPanel(new BorderLayout());
        center.setBackground(BG_MAIN);

        JPanel topSection = new JPanel();
        topSection.setLayout(new BoxLayout(topSection, BoxLayout.Y_AXIS));
        topSection.setBackground(BG_MAIN);
        topSection.setBorder(new EmptyBorder(16, 24, 8, 24));
        topSection.add(buildStudentInputPanel());
        topSection.add(Box.createVerticalStrut(12));
        topSection.add(buildButtonPanel());

        center.add(topSection,        BorderLayout.NORTH);
        center.add(buildOutputPanel(), BorderLayout.CENTER);
        return center;
    }

    /** Student ID text field + Status combo box in one row. */
    private JPanel buildStudentInputPanel() {
        JPanel panel = new JPanel(new FlowLayout(FlowLayout.LEFT, 16, 4));
        panel.setBackground(BG_MAIN);

        studentIdField = makeTextField(18);

        statusCombo = new JComboBox<>(new String[]{
            Constants.LABEL_PRESENT, Constants.LABEL_ABSENT
        });
        statusCombo.setFont(FONT_FIELD);
        statusCombo.setBackground(BG_INPUT);
        statusCombo.setForeground(FG_FIELD);
        statusCombo.setPreferredSize(new Dimension(160, 34));

        panel.add(makeLabel("Student ID :"));
        panel.add(studentIdField);
        panel.add(Box.createHorizontalStrut(16));
        panel.add(makeLabel("Attendance Status :"));
        panel.add(statusCombo);
        return panel;
    }

    /** All action buttons arranged in two logical groups. */
    private JPanel buildButtonPanel() {
        JPanel panel = new JPanel(new FlowLayout(FlowLayout.LEFT, 10, 4));
        panel.setBackground(BG_MAIN);

        markAttendanceButton = makeButton("Mark Attendance",     new Color(40, 140, 80),  Color.WHITE);
        historyButton        = makeButton("Attendance History",  new Color(55, 85, 165),  Color.WHITE);
        percentageButton     = makeButton("Attendance %",        new Color(55, 85, 165),  Color.WHITE);
        viewAllButton        = makeButton("View All Records",    new Color(55, 85, 165),  Color.WHITE);
        clearButton          = makeButton("Clear",               new Color(75, 75, 100),  Color.WHITE);
        exitButton           = makeButton("Exit",                new Color(145, 40, 40),  Color.WHITE);

        markAttendanceButton.addActionListener(e -> doMarkAttendance());
        historyButton.addActionListener(e -> doGetHistory());
        percentageButton.addActionListener(e -> doGetPercentage());
        viewAllButton.addActionListener(e -> doViewAll());
        clearButton.addActionListener(e -> outputArea.setText(""));
        exitButton.addActionListener(e -> exitApplication());

        panel.add(markAttendanceButton);
        panel.add(historyButton);
        panel.add(percentageButton);
        panel.add(viewAllButton);
        panel.add(Box.createHorizontalStrut(20));
        panel.add(clearButton);
        panel.add(exitButton);
        return panel;
    }

    /** Scrollable output text area that displays all server responses. */
    private JPanel buildOutputPanel() {
        JPanel panel = new JPanel(new BorderLayout());
        panel.setBackground(BG_MAIN);
        panel.setBorder(new EmptyBorder(8, 24, 16, 24));

        JLabel outputHeader = new JLabel("  OUTPUT");
        outputHeader.setFont(FONT_LABEL);
        outputHeader.setForeground(FG_DIM);
        outputHeader.setBackground(BG_PANEL);
        outputHeader.setOpaque(true);
        outputHeader.setBorder(new EmptyBorder(7, 14, 7, 0));

        outputArea = new JTextArea();
        outputArea.setEditable(false);
        outputArea.setFont(FONT_MONO);
        outputArea.setBackground(BG_OUTPUT);
        outputArea.setForeground(OUTPUT_FG);
        outputArea.setCaretColor(OUTPUT_FG);
        outputArea.setLineWrap(true);
        outputArea.setWrapStyleWord(true);
        outputArea.setBorder(new EmptyBorder(14, 18, 14, 18));
        outputArea.setText(
            "  Welcome to the Distributed Attendance Management System\n\n" +
            "  Getting started:\n" +
            "  1. Enter the server IP address (default: localhost)\n" +
            "  2. Click 'Connect' to establish a connection\n" +
            "  3. Enter a Student ID and use the buttons above\n"
        );

        JScrollPane scroll = new JScrollPane(outputArea);
        scroll.setBorder(BorderFactory.createLineBorder(new Color(50, 50, 80)));
        scroll.setBackground(BG_OUTPUT);
        scroll.getVerticalScrollBar().setUnitIncrement(16);

        panel.add(outputHeader, BorderLayout.NORTH);
        panel.add(scroll,       BorderLayout.CENTER);
        return panel;
    }

    /** Thin information bar at the very bottom of the window. */
    private JPanel buildStatusBar() {
        JPanel bar = new JPanel(new FlowLayout(FlowLayout.LEFT, 18, 5));
        bar.setBackground(new Color(14, 14, 28));
        bar.setBorder(new MatteBorder(1, 0, 0, 0, new Color(50, 50, 80)));

        JLabel info = new JLabel(
            Constants.UNIVERSITY_NAME + "  |  " + Constants.COURSE_CODE +
            "  |  Parallel Processing and Distributed System Lab");
        info.setFont(FONT_SMALL);
        info.setForeground(FG_DIM);
        bar.add(info);
        return bar;
    }

    // -----------------------------------------------------------------------
    // RMI Actions — each uses a SwingWorker so the EDT never blocks
    // -----------------------------------------------------------------------

    private void doConnect() {
        String host = serverIpField.getText().trim();
        if (host.isEmpty()) {
            showOutput("Please enter a server IP address.");
            return;
        }
        if (client.isConnected()) {
            showOutput("Already connected to server at " + client.getServerHost() + ".\n"
                + "Exit and relaunch the client to connect to a different server.");
            return;
        }

        connectButton.setEnabled(false);
        connectButton.setText("Connecting...");
        connectionStatusLabel.setText("● Connecting...");
        connectionStatusLabel.setForeground(COLOR_YELLOW);

        new SwingWorker<String, Void>() {
            @Override
            protected String doInBackground() throws Exception {
                return client.connect(host);
            }

            @Override
            protected void done() {
                try {
                    String response = get();
                    connectionStatusLabel.setText("● Connected");
                    connectionStatusLabel.setForeground(COLOR_GREEN);
                    connectButton.setText("✓ Connected");
                    connectButton.setBackground(new Color(30, 100, 50));
                    setActionButtonsEnabled(true);
                    showOutput(
                        "Connection established successfully!\n\n"
                        + "Server : " + host               + "\n"
                        + "Port   : " + Constants.RMI_PORT + "\n"
                        + "Status : " + response
                    );
                } catch (ExecutionException ex) {
                    Throwable cause = ex.getCause();
                    String msg = (cause != null) ? cause.getMessage() : ex.getMessage();
                    connectionStatusLabel.setText("● Connection Failed");
                    connectionStatusLabel.setForeground(COLOR_RED);
                    connectButton.setText("  Connect  ");
                    connectButton.setEnabled(true);
                    showOutput(
                        "Connection failed!\n\n"
                        + "Host   : " + host + "\n"
                        + "Error  : " + msg  + "\n\n"
                        + "Ensure the server is running and the host address is correct."
                    );
                } catch (Exception ex) {
                    connectButton.setText("  Connect  ");
                    connectButton.setEnabled(true);
                    showOutput("Unexpected error: " + ex.getMessage());
                }
            }
        }.execute();
    }

    private void doMarkAttendance() {
        String id = studentIdField.getText().trim();
        if (id.isEmpty()) {
            showOutput("Please enter a Student ID.");
            return;
        }
        String status = (String) statusCombo.getSelectedItem();
        setActionButtonsEnabled(false);

        new SwingWorker<String, Void>() {
            @Override
            protected String doInBackground() throws Exception {
                return client.markAttendance(id, status);
            }

            @Override
            protected void done() {
                try {
                    showOutput(get());
                } catch (ExecutionException ex) {
                    showOutput("Error: " + extractMessage(ex));
                } catch (Exception ex) {
                    showOutput("Error: " + ex.getMessage());
                } finally {
                    setActionButtonsEnabled(true);
                }
            }
        }.execute();
    }

    private void doGetHistory() {
        String id = studentIdField.getText().trim();
        if (id.isEmpty()) {
            showOutput("Please enter a Student ID.");
            return;
        }
        setActionButtonsEnabled(false);

        new SwingWorker<StudentAttendance, Void>() {
            @Override
            protected StudentAttendance doInBackground() throws Exception {
                return client.getAttendanceHistory(id);
            }

            @Override
            protected void done() {
                try {
                    StudentAttendance record = get();
                    showOutput("ATTENDANCE HISTORY\n\n" + record.toString());
                } catch (ExecutionException ex) {
                    showOutput("Error: " + extractMessage(ex));
                } catch (Exception ex) {
                    showOutput("Error: " + ex.getMessage());
                } finally {
                    setActionButtonsEnabled(true);
                }
            }
        }.execute();
    }

    private void doGetPercentage() {
        String id = studentIdField.getText().trim();
        if (id.isEmpty()) {
            showOutput("Please enter a Student ID.");
            return;
        }
        setActionButtonsEnabled(false);

        new SwingWorker<StudentAttendance, Void>() {
            @Override
            protected StudentAttendance doInBackground() throws Exception {
                return client.getAttendancePercentage(id);
            }

            @Override
            protected void done() {
                try {
                    showOutput(formatPercentageView(get()));
                } catch (ExecutionException ex) {
                    showOutput("Error: " + extractMessage(ex));
                } catch (Exception ex) {
                    showOutput("Error: " + ex.getMessage());
                } finally {
                    setActionButtonsEnabled(true);
                }
            }
        }.execute();
    }

    private void doViewAll() {
        setActionButtonsEnabled(false);

        new SwingWorker<List<StudentAttendance>, Void>() {
            @Override
            protected List<StudentAttendance> doInBackground() throws Exception {
                return client.getAllRecords();
            }

            @Override
            protected void done() {
                try {
                    showOutput(formatAllRecords(get()));
                } catch (ExecutionException ex) {
                    showOutput("Error: " + extractMessage(ex));
                } catch (Exception ex) {
                    showOutput("Error: " + ex.getMessage());
                } finally {
                    setActionButtonsEnabled(true);
                }
            }
        }.execute();
    }

    // -----------------------------------------------------------------------
    // Output formatters
    // -----------------------------------------------------------------------

    /**
     * Formats the percentage-only view of a student record (no history list).
     *
     * Example:
     *   ════════════════════════════════════════
     *     ATTENDANCE PERCENTAGE REPORT
     *   ════════════════════════════════════════
     *     Student ID           : S001
     *     Present              : 8
     *     Absent               : 2
     *     Total Classes        : 10
     *     Attendance %         : 80.00%
     *   ════════════════════════════════════════
     */
    private String formatPercentageView(StudentAttendance r) {
        String div = "════════════════════════════════════════";
        return div + "\n"
             + "  ATTENDANCE PERCENTAGE REPORT\n"
             + div + "\n"
             + String.format("  %-22s : %s%n",  "Student ID",    r.getStudentId())
             + String.format("  %-22s : %d%n",  "Present",       r.getPresentCount())
             + String.format("  %-22s : %d%n",  "Absent",        r.getAbsentCount())
             + String.format("  %-22s : %d%n",  "Total Classes", r.getTotalClasses())
             + String.format("  %-22s : %s%n",  "Attendance %",  r.getFormattedPercentage())
             + div;
    }

    /**
     * Formats the complete list of all student records for the "View All" view.
     *
     * Each record uses StudentAttendance.toString() which shows full history.
     */
    private String formatAllRecords(List<StudentAttendance> records) {
        String div = "════════════════════════════════════════";
        StringBuilder sb = new StringBuilder();
        sb.append(div).append("\n");
        sb.append("  ALL STUDENT ATTENDANCE RECORDS\n");
        sb.append(String.format("  Total Records : %d%n", records.size()));
        sb.append(div).append("\n\n");
        for (StudentAttendance r : records) {
            sb.append(r.toString()).append("\n\n");
        }
        return sb.toString().trim();
    }

    // -----------------------------------------------------------------------
    // UI helpers
    // -----------------------------------------------------------------------

    /** Displays text in the output area, scrolled back to the top. */
    private void showOutput(String text) {
        outputArea.setText(text);
        outputArea.setCaretPosition(0);
    }

    /**
     * Enables or disables the four RMI action buttons.
     *
     * Clear and Exit are always accessible regardless of connection state.
     */
    private void setActionButtonsEnabled(boolean enabled) {
        markAttendanceButton.setEnabled(enabled);
        historyButton.setEnabled(enabled);
        percentageButton.setEnabled(enabled);
        viewAllButton.setEnabled(enabled);
    }

    private JLabel makeLabel(String text) {
        JLabel label = new JLabel(text);
        label.setFont(FONT_LABEL);
        label.setForeground(FG_MAIN);
        return label;
    }

    private JTextField makeTextField(int columns) {
        JTextField field = new JTextField(columns);
        field.setFont(FONT_FIELD);
        field.setBackground(BG_INPUT);
        field.setForeground(FG_FIELD);
        field.setCaretColor(FG_FIELD);
        field.setBorder(BorderFactory.createCompoundBorder(
            BorderFactory.createLineBorder(new Color(80, 80, 130)),
            new EmptyBorder(7, 10, 7, 10)
        ));
        return field;
    }

    private JButton makeButton(String text, Color bg, Color fg) {
        JButton button = new JButton(text);
        button.setFont(FONT_BUTTON);
        button.setBackground(bg);
        button.setForeground(fg);
        button.setOpaque(true);
        button.setFocusPainted(false);
        button.setBorder(BorderFactory.createCompoundBorder(
            BorderFactory.createLineBorder(bg.brighter(), 1),
            new EmptyBorder(9, 14, 9, 14)
        ));
        button.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        return button;
    }

    /** Extracts the most useful message from an ExecutionException. */
    private String extractMessage(ExecutionException ex) {
        Throwable cause = ex.getCause();
        return (cause != null) ? cause.getMessage() : ex.getMessage();
    }

    private void exitApplication() {
        int choice = JOptionPane.showConfirmDialog(
            this, "Exit the application?", "Confirm Exit",
            JOptionPane.YES_NO_OPTION, JOptionPane.QUESTION_MESSAGE);
        if (choice == JOptionPane.YES_OPTION) {
            client.disconnect();
            System.exit(0);
        }
    }
}
