package attendance.server;

import attendance.util.Constants;

import javax.swing.*;
import javax.swing.border.EmptyBorder;
import javax.swing.border.MatteBorder;
import java.awt.*;
import java.awt.event.WindowAdapter;
import java.awt.event.WindowEvent;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;

/**
 * Server monitoring window.
 *
 * Displays server status, port number, connected client count, and a
 * real-time scrolling log of every client request.
 *
 * Thread safety: every public method that touches a Swing component wraps
 * its update inside SwingUtilities.invokeLater(). This is required because
 * AttendanceServiceImpl methods run on RMI worker threads, not the EDT.
 */
public class ServerGUI extends JFrame {

    // -----------------------------------------------------------------------
    // Color palette — professional dark theme
    // -----------------------------------------------------------------------
    private static final Color BG_MAIN       = new Color(18,  18,  35);
    private static final Color BG_PANEL      = new Color(28,  28,  52);
    private static final Color BG_LOG        = new Color(10,  10,  22);
    private static final Color FG_MAIN       = new Color(220, 220, 240);
    private static final Color FG_DIM        = new Color(150, 150, 195);
    private static final Color COLOR_GREEN   = new Color(80,  210, 120);
    private static final Color COLOR_YELLOW  = new Color(210, 185, 60);
    private static final Color COLOR_RED     = new Color(240, 80,  80);
    private static final Color ACCENT        = new Color(100, 180, 255);
    private static final Color LOG_FG        = new Color(180, 230, 180);

    // -----------------------------------------------------------------------
    // Fonts
    // -----------------------------------------------------------------------
    private static final Font FONT_TITLE  = new Font("Segoe UI", Font.BOLD,  20);
    private static final Font FONT_LABEL  = new Font("Segoe UI", Font.BOLD,  13);
    private static final Font FONT_PLAIN  = new Font("Segoe UI", Font.PLAIN, 13);
    private static final Font FONT_MONO   = new Font("Consolas", Font.PLAIN, 12);
    private static final Font FONT_BUTTON = new Font("Segoe UI", Font.BOLD,  13);
    private static final Font FONT_STATUS = new Font("Segoe UI", Font.BOLD,  15);
    private static final Font FONT_SMALL  = new Font("Segoe UI", Font.PLAIN, 11);

    // -----------------------------------------------------------------------
    // Dynamic UI components
    // -----------------------------------------------------------------------
    private JLabel    statusValueLabel;
    private JLabel    clientCountLabel;
    private JTextArea logArea;
    private JButton   shutdownButton;

    // -----------------------------------------------------------------------
    // State
    // -----------------------------------------------------------------------
    private Runnable shutdownAction;
    private boolean  isRunning = false;

    // -----------------------------------------------------------------------
    // Constructor
    // -----------------------------------------------------------------------

    public ServerGUI() {
        super(Constants.SERVER_TITLE);
        buildUI();
        setDefaultCloseOperation(JFrame.DO_NOTHING_ON_CLOSE);
        addWindowListener(new WindowAdapter() {
            @Override
            public void windowClosing(WindowEvent e) {
                handleShutdown();
            }
        });
        setMinimumSize(new Dimension(820, 600));
        setPreferredSize(new Dimension(960, 720));
        pack();
        setLocationRelativeTo(null);
    }

    // -----------------------------------------------------------------------
    // Public API — all methods are thread-safe
    // -----------------------------------------------------------------------

    /**
     * Appends a timestamped message to the server log area.
     *
     * Safe to call from any thread (RMI worker, main thread, etc.).
     * The actual Swing update is always dispatched to the EDT.
     *
     * @param message the log content to append
     */
    public void appendLog(String message) {
        SwingUtilities.invokeLater(() -> {
            String ts = LocalDateTime.now().format(DateTimeFormatter.ofPattern("HH:mm:ss"));
            logArea.append("\n[" + ts + "]\n" + message + "\n");
            logArea.setCaretPosition(logArea.getDocument().getLength());
        });
    }

    /**
     * Updates the server status label.
     *
     * @param running true = green RUNNING, false = red STOPPED
     */
    public void setServerRunning(boolean running) {
        SwingUtilities.invokeLater(() -> {
            isRunning = running;
            if (running) {
                statusValueLabel.setText("● RUNNING");
                statusValueLabel.setForeground(COLOR_GREEN);
                shutdownButton.setEnabled(true);
            } else {
                statusValueLabel.setText("● STOPPED");
                statusValueLabel.setForeground(COLOR_RED);
                shutdownButton.setEnabled(false);
            }
        });
    }

    /**
     * Updates the connected-client counter label.
     *
     * @param count current number of connected clients
     */
    public void setClientCount(int count) {
        SwingUtilities.invokeLater(() -> clientCountLabel.setText(String.valueOf(count)));
    }

    /**
     * Registers a callback that is invoked when the user confirms shutdown.
     *
     * AttendanceServer calls this after successfully binding the remote object.
     *
     * @param action the shutdown logic (unbind + unexport)
     */
    public void setShutdownAction(Runnable action) {
        this.shutdownAction = action;
    }

    // -----------------------------------------------------------------------
    // UI Construction
    // -----------------------------------------------------------------------

    private void buildUI() {
        getContentPane().setBackground(BG_MAIN);
        setLayout(new BorderLayout());
        add(buildNorthPanel(),  BorderLayout.NORTH);
        add(buildCenterPanel(), BorderLayout.CENTER);
        add(buildSouthPanel(),  BorderLayout.SOUTH);
    }

    private JPanel buildNorthPanel() {
        JPanel north = new JPanel();
        north.setLayout(new BoxLayout(north, BoxLayout.Y_AXIS));
        north.setBackground(BG_PANEL);
        north.setBorder(BorderFactory.createCompoundBorder(
            new MatteBorder(0, 0, 2, 0, new Color(60, 60, 110)),
            new EmptyBorder(18, 24, 16, 24)
        ));

        // Application title
        JLabel appTitle = new JLabel(Constants.APP_TITLE, SwingConstants.CENTER);
        appTitle.setFont(FONT_TITLE);
        appTitle.setForeground(ACCENT);
        appTitle.setAlignmentX(Component.CENTER_ALIGNMENT);
        north.add(appTitle);

        north.add(Box.createVerticalStrut(5));

        // University and course sub-title
        JLabel uniLabel = new JLabel(
            Constants.UNIVERSITY_NAME + "   ·   " + Constants.COURSE_CODE,
            SwingConstants.CENTER);
        uniLabel.setFont(FONT_PLAIN);
        uniLabel.setForeground(FG_DIM);
        uniLabel.setAlignmentX(Component.CENTER_ALIGNMENT);
        north.add(uniLabel);

        north.add(Box.createVerticalStrut(20));

        // Initialise the dynamic labels before building info blocks
        statusValueLabel = new JLabel("● INITIALIZING");
        statusValueLabel.setFont(FONT_STATUS);
        statusValueLabel.setForeground(COLOR_YELLOW);

        JLabel portValueLabel = new JLabel(String.valueOf(Constants.RMI_PORT));
        portValueLabel.setFont(FONT_STATUS);
        portValueLabel.setForeground(FG_MAIN);

        clientCountLabel = new JLabel("0");
        clientCountLabel.setFont(FONT_STATUS);
        clientCountLabel.setForeground(ACCENT);

        // Info block row: Status | RMI Port | Connected Clients
        JPanel infoRow = new JPanel(new FlowLayout(FlowLayout.CENTER, 70, 0));
        infoRow.setBackground(BG_PANEL);
        infoRow.add(buildInfoBlock("SERVER STATUS",      statusValueLabel));
        infoRow.add(buildInfoBlock("RMI PORT",           portValueLabel));
        infoRow.add(buildInfoBlock("CONNECTED CLIENTS",  clientCountLabel));
        north.add(infoRow);

        return north;
    }

    /**
     * Builds one labelled value block for the status row.
     *
     * ┌─────────────────┐
     * │  SERVER STATUS  │  ← small dim label
     * │   ● RUNNING     │  ← large value label (the field reference passed in)
     * └─────────────────┘
     */
    private JPanel buildInfoBlock(String title, JLabel valueLabel) {
        JPanel block = new JPanel();
        block.setLayout(new BoxLayout(block, BoxLayout.Y_AXIS));
        block.setBackground(BG_PANEL);

        JLabel titleLabel = new JLabel(title);
        titleLabel.setFont(FONT_SMALL);
        titleLabel.setForeground(FG_DIM);
        titleLabel.setAlignmentX(Component.CENTER_ALIGNMENT);

        valueLabel.setAlignmentX(Component.CENTER_ALIGNMENT);

        block.add(titleLabel);
        block.add(Box.createVerticalStrut(5));
        block.add(valueLabel);
        return block;
    }

    private JPanel buildCenterPanel() {
        JPanel center = new JPanel(new BorderLayout());
        center.setBackground(BG_MAIN);
        center.setBorder(new EmptyBorder(16, 20, 8, 20));

        // "SERVER LOG" section header
        JLabel logHeader = new JLabel("  SERVER LOG");
        logHeader.setFont(FONT_LABEL);
        logHeader.setForeground(FG_DIM);
        logHeader.setBackground(BG_PANEL);
        logHeader.setOpaque(true);
        logHeader.setBorder(new EmptyBorder(8, 14, 8, 0));

        // Scrollable log text area — resembles a terminal window
        logArea = new JTextArea();
        logArea.setEditable(false);
        logArea.setFont(FONT_MONO);
        logArea.setBackground(BG_LOG);
        logArea.setForeground(LOG_FG);
        logArea.setCaretColor(LOG_FG);
        logArea.setLineWrap(true);
        logArea.setWrapStyleWord(true);
        logArea.setBorder(new EmptyBorder(12, 16, 12, 16));
        logArea.setText(
            "  " + Constants.APP_TITLE + "\n" +
            "  " + Constants.UNIVERSITY_NAME + " — " + Constants.COURSE_CODE + "\n" +
            "  ─────────────────────────────────────────\n" +
            "  Initializing server, please wait...\n"
        );

        JScrollPane scroll = new JScrollPane(logArea);
        scroll.setBorder(BorderFactory.createLineBorder(new Color(50, 50, 80)));
        scroll.setBackground(BG_LOG);
        scroll.getVerticalScrollBar().setUnitIncrement(16);

        center.add(logHeader, BorderLayout.NORTH);
        center.add(scroll,    BorderLayout.CENTER);
        return center;
    }

    private JPanel buildSouthPanel() {
        JPanel south = new JPanel(new FlowLayout(FlowLayout.RIGHT, 20, 12));
        south.setBackground(BG_PANEL);
        south.setBorder(new MatteBorder(2, 0, 0, 0, new Color(60, 60, 110)));

        shutdownButton = new JButton("  ⏹  Shutdown Server  ");
        shutdownButton.setFont(FONT_BUTTON);
        shutdownButton.setBackground(new Color(155, 45, 45));
        shutdownButton.setForeground(Color.WHITE);
        shutdownButton.setOpaque(true);
        shutdownButton.setFocusPainted(false);
        shutdownButton.setBorder(BorderFactory.createCompoundBorder(
            BorderFactory.createLineBorder(new Color(200, 80, 80), 1, true),
            new EmptyBorder(10, 18, 10, 18)
        ));
        shutdownButton.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        shutdownButton.setEnabled(false); // enabled only once the server is running
        shutdownButton.addActionListener(e -> handleShutdown());

        south.add(shutdownButton);
        return south;
    }

    // -----------------------------------------------------------------------
    // Shutdown logic
    // -----------------------------------------------------------------------

    private void handleShutdown() {
        if (!isRunning) {
            int choice = JOptionPane.showConfirmDialog(
                this, "The server has already stopped.\nClose this window?",
                "Close", JOptionPane.YES_NO_OPTION, JOptionPane.QUESTION_MESSAGE);
            if (choice == JOptionPane.YES_OPTION) {
                System.exit(0);
            }
            return;
        }

        int choice = JOptionPane.showConfirmDialog(
            this,
            "Are you sure you want to shut down the server?\n" +
            "All connected clients will lose their connection.",
            "Confirm Shutdown",
            JOptionPane.YES_NO_OPTION,
            JOptionPane.WARNING_MESSAGE
        );

        if (choice == JOptionPane.YES_OPTION) {
            if (shutdownAction != null) {
                shutdownAction.run();
            }
            setServerRunning(false);
            appendLog("Server has been shut down gracefully.");
            // Allow the window to be closed normally after shutdown
            setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        }
    }
}
