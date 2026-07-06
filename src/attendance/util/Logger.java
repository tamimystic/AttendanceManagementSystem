package attendance.util;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;

/**
 * Lightweight, dependency-free logger that produces consistently formatted,
 * timestamped log lines for both the server and the client.
 *
 * All methods are static — this class is never instantiated.
 * Output goes to System.out (info/warn) and System.err (error) so that
 * IDEs and terminal windows colour them differently.
 */
public final class Logger {

    /** Formatter used for every timestamp produced by this logger. */
    private static final DateTimeFormatter TIMESTAMP_FORMATTER =
            DateTimeFormatter.ofPattern("yyyy-MM-dd hh:mm:ss a");

    /**
     * Shorter formatter used when building single-line history entries such as:
     *   "2026-07-05 10:32 AM"
     */
    private static final DateTimeFormatter HISTORY_FORMATTER =
            DateTimeFormatter.ofPattern("yyyy-MM-dd hh:mm a");

    // -----------------------------------------------------------------------
    // Private constructor — utility class, not instantiable.
    // -----------------------------------------------------------------------

    private Logger() {
        throw new UnsupportedOperationException("Logger is a utility class.");
    }

    // -----------------------------------------------------------------------
    // Public Logging Methods
    // -----------------------------------------------------------------------

    /**
     * Logs an informational message to System.out.
     *
     * Output format:
     *   [INFO]  2026-07-05 10:32:00 AM  Client : 192.168.0.1 | Student : S001 | Status : Present
     *
     * @param message the message to log
     */
    public static void info(String message) {
        System.out.println(buildLine(Constants.LOG_INFO, message));
    }

    /**
     * Logs a warning message to System.out.
     *
     * @param message the warning to log
     */
    public static void warn(String message) {
        System.out.println(buildLine(Constants.LOG_WARN, message));
    }

    /**
     * Logs an error message to System.err so that IDEs highlight it in red.
     *
     * @param message the error description
     */
    public static void error(String message) {
        System.err.println(buildLine(Constants.LOG_ERROR, message));
    }

    /**
     * Logs an error message together with the exception's message to System.err.
     *
     * @param message   the human-readable error description
     * @param throwable the exception whose message will be appended
     */
    public static void error(String message, Throwable throwable) {
        System.err.println(buildLine(Constants.LOG_ERROR,
                message + " — " + throwable.getMessage()));
    }

    // -----------------------------------------------------------------------
    // Server Request Log Block
    // -----------------------------------------------------------------------

    /**
     * Builds a multi-line, structured log block that the ServerGUI appends to
     * its log area whenever a client request completes.
     *
     * Example output:
     *
     *   ─────────────────────────────────────────
     *   [INFO]
     *   Client  : 192.168.0.12
     *   Student : S001
     *   Status  : Present
     *   Time    : 10:35:21 AM
     *   ─────────────────────────────────────────
     *
     * @param clientAddress the remote client IP or hostname
     * @param studentId     the student whose record was modified
     * @param status        human-readable status ("Present" or "Absent")
     * @return the complete formatted block as a single String
     */
    public static String buildRequestLog(String clientAddress,
                                         String studentId,
                                         String status) {
        String divider = "─────────────────────────────────────────";
        String time    = LocalDateTime.now()
                                      .format(DateTimeFormatter.ofPattern("hh:mm:ss a"));

        return divider + "\n"
             + Constants.LOG_INFO + "\n"
             + "Client  : " + clientAddress + "\n"
             + "Student : " + studentId     + "\n"
             + "Status  : " + status        + "\n"
             + "Time    : " + time          + "\n"
             + divider;
    }

    /**
     * Builds a multi-line error block for the ServerGUI log area.
     *
     * @param clientAddress the remote client IP or hostname (may be "Unknown")
     * @param detail        a short description of what went wrong
     * @return the formatted error block
     */
    public static String buildErrorLog(String clientAddress, String detail) {
        String divider = "─────────────────────────────────────────";
        String time    = LocalDateTime.now()
                                      .format(DateTimeFormatter.ofPattern("hh:mm:ss a"));

        return divider + "\n"
             + Constants.LOG_ERROR + "\n"
             + "Client  : " + clientAddress + "\n"
             + "Detail  : " + detail        + "\n"
             + "Time    : " + time          + "\n"
             + divider;
    }

    // -----------------------------------------------------------------------
    // Timestamp Helpers
    // -----------------------------------------------------------------------

    /**
     * Returns the current date and time as a full timestamp string.
     *
     * Example: "2026-07-05 10:32:00 AM"
     *
     * @return formatted timestamp
     */
    public static String now() {
        return LocalDateTime.now().format(TIMESTAMP_FORMATTER);
    }

    /**
     * Returns the current date and time in the compact format used when
     * building individual history entries inside StudentAttendance.
     *
     * Example: "2026-07-05 10:32 AM"
     *
     * @return compact formatted timestamp
     */
    public static String historyTimestamp() {
        return LocalDateTime.now().format(HISTORY_FORMATTER);
    }

    // -----------------------------------------------------------------------
    // Private Helpers
    // -----------------------------------------------------------------------

    /**
     * Assembles a single-line log entry with a level prefix and timestamp.
     *
     * Format: "[INFO]  2026-07-05 10:32:00 AM  <message>"
     *
     * @param level   the log level prefix, e.g. "[INFO]"
     * @param message the message body
     * @return the fully formatted log line
     */
    private static String buildLine(String level, String message) {
        return level + "  " + LocalDateTime.now().format(TIMESTAMP_FORMATTER)
             + "  " + message;
    }
}
