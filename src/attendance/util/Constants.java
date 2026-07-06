package attendance.util;

/**
 * Central configuration constants shared across the entire application.
 *
 * Both the server and the client import from here, so changing a single
 * value in this file propagates to the whole system without hunting for
 * magic strings scattered across multiple classes.
 */
public final class Constants {

    // -----------------------------------------------------------------------
    // RMI Network Configuration
    // -----------------------------------------------------------------------

    /** Port number on which the RMI registry listens. Default: 1099. */
    public static final int RMI_PORT = 1099;

    /**
     * Name under which the remote object is bound in the RMI registry.
     * The server calls Naming.rebind(SERVICE_NAME, impl).
     * The client calls Naming.lookup(buildServiceUrl(host)).
     */
    public static final String SERVICE_NAME = "AttendanceService";

    /** Default server hostname used by the client GUI text field. */
    public static final String DEFAULT_SERVER_HOST = "localhost";

    // -----------------------------------------------------------------------
    // Attendance Status Tokens
    // -----------------------------------------------------------------------

    /** Compact token stored internally in the attendance history list. */
    public static final String STATUS_PRESENT = "P";

    /** Compact token stored internally in the attendance history list. */
    public static final String STATUS_ABSENT = "A";

    /** Human-readable label displayed in the GUI and reports. */
    public static final String LABEL_PRESENT = "Present";

    /** Human-readable label displayed in the GUI and reports. */
    public static final String LABEL_ABSENT = "Absent";

    // -----------------------------------------------------------------------
    // Pre-loaded Student IDs
    // -----------------------------------------------------------------------

    /**
     * Student IDs that are inserted into the server's in-memory database on
     * startup so that "View All Records" is immediately demonstrable without
     * needing to mark attendance first.
     */
    public static final String[] PRELOADED_STUDENT_IDS = {
        "223311232", "223311215"
    };

    // -----------------------------------------------------------------------
    // GUI Labels and Title Strings
    // -----------------------------------------------------------------------

    public static final String APP_TITLE       = "Distributed Attendance Management System";
    public static final String SERVER_TITLE    = APP_TITLE + " — Server";
    public static final String CLIENT_TITLE    = APP_TITLE + " — Client";
    public static final String UNIVERSITY_NAME = "Varendra University";
    public static final String COURSE_CODE     = "CSE 434";

    // -----------------------------------------------------------------------
    // Log Level Prefixes
    // -----------------------------------------------------------------------

    public static final String LOG_INFO  = "[INFO]";
    public static final String LOG_ERROR = "[ERROR]";
    public static final String LOG_WARN  = "[WARN]";

    // -----------------------------------------------------------------------
    // Timeout / Retry
    // -----------------------------------------------------------------------

    /**
     * Milliseconds the client GUI waits before declaring a connection attempt
     * timed out. Used by SwingWorker cancel logic.
     */
    public static final int CONNECTION_TIMEOUT_MS = 5000;

    // -----------------------------------------------------------------------
    // Private constructor — this class must never be instantiated.
    // -----------------------------------------------------------------------

    private Constants() {
        throw new UnsupportedOperationException("Constants is a utility class.");
    }

    // -----------------------------------------------------------------------
    // Helper Methods
    // -----------------------------------------------------------------------

    /**
     * Builds the full RMI service URL for a given host.
     *
     * Example output: "rmi://192.168.0.10:1099/AttendanceService"
     *
     * @param host the server hostname or IP address
     * @return the complete RMI lookup URL string
     */
    public static String buildServiceUrl(String host) {
        return "rmi://" + host + ":" + RMI_PORT + "/" + SERVICE_NAME;
    }

    /**
     * Converts a compact internal token ("P" or "A") to its human-readable label.
     *
     * @param token the compact token stored in the history list
     * @return "Present", "Absent", or the raw token if unrecognised
     */
    public static String tokenToLabel(String token) {
        switch (token) {
            case STATUS_PRESENT: return LABEL_PRESENT;
            case STATUS_ABSENT:  return LABEL_ABSENT;
            default:             return token;
        }
    }
}
