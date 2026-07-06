package attendance.model;

import attendance.util.Constants;
import attendance.util.Logger;

import java.io.Serial;
import java.io.Serializable;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * Represents a single student's complete attendance record.
 *
 * This class is the only data model in the system. It is transmitted over
 * the network by Java RMI as a return value, so it must implement Serializable.
 *
 * Attendance history is stored internally as compact tokens ("P" / "A") with
 * a timestamp prefix. The display layer is responsible for expanding them to
 * "Present" / "Absent" using Constants.tokenToLabel().
 *
 * Thread safety note:
 * Individual method calls on this object are NOT thread-safe on their own.
 * Thread safety is enforced at the ConcurrentHashMap.compute() level inside
 * AttendanceServiceImpl, which ensures only one thread mutates a given
 * StudentAttendance instance at a time.
 */
public class StudentAttendance implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    // -----------------------------------------------------------------------
    // Fields
    // -----------------------------------------------------------------------

    private final String studentId;
    private int presentCount;
    private int absentCount;

    /**
     * Each entry has the format: "2026-07-05 10:32 AM - P"
     * The compact token ("P" or "A") is stored, not the full label.
     */
    private final List<String> history;

    // -----------------------------------------------------------------------
    // Constructors
    // -----------------------------------------------------------------------

    /**
     * Creates a new student record with zero attendance and an empty history.
     *
     * @param studentId the unique identifier for this student (e.g., "S001")
     */
    public StudentAttendance(String studentId) {
        this.studentId    = studentId;
        this.presentCount = 0;
        this.absentCount  = 0;
        this.history      = new ArrayList<>();
    }

    /**
     * Copy constructor — creates a deep copy of an existing record.
     *
     * Used when the server needs to return a snapshot of a record to a client
     * without exposing the live mutable object across the RMI boundary.
     *
     * @param source the record to copy
     */
    public StudentAttendance(StudentAttendance source) {
        this.studentId    = source.studentId;
        this.presentCount = source.presentCount;
        this.absentCount  = source.absentCount;
        this.history      = new ArrayList<>(source.history);
    }

    // -----------------------------------------------------------------------
    // Business Logic
    // -----------------------------------------------------------------------

    /**
     * Records one "Present" entry for this student.
     *
     * Increments the present counter and appends a timestamped "P" entry
     * to the history list.
     */
    public void markPresent() {
        presentCount++;
        history.add(Logger.historyTimestamp() + " - " + Constants.STATUS_PRESENT);
    }

    /**
     * Records one "Absent" entry for this student.
     *
     * Increments the absent counter and appends a timestamped "A" entry
     * to the history list.
     */
    public void markAbsent() {
        absentCount++;
        history.add(Logger.historyTimestamp() + " - " + Constants.STATUS_ABSENT);
    }

    /**
     * Calculates the attendance percentage.
     *
     * Formula: (presentCount / totalClasses) * 100
     * Returns 0.0 if no classes have been recorded yet to avoid division by zero.
     *
     * @return attendance percentage as a double, e.g. 90.0
     */
    public double getAttendancePercentage() {
        int total = presentCount + absentCount;
        if (total == 0) {
            return 0.0;
        }
        return ((double) presentCount / total) * 100.0;
    }

    /**
     * Returns the attendance percentage formatted as a display string.
     *
     * Example: "90.00%"
     *
     * @return formatted percentage string
     */
    public String getFormattedPercentage() {
        return String.format("%.2f%%", getAttendancePercentage());
    }

    /**
     * Returns the total number of classes recorded for this student.
     *
     * @return sum of present and absent counts
     */
    public int getTotalClasses() {
        return presentCount + absentCount;
    }

    // -----------------------------------------------------------------------
    // Getters
    // -----------------------------------------------------------------------

    public String getStudentId() {
        return studentId;
    }

    public int getPresentCount() {
        return presentCount;
    }

    public int getAbsentCount() {
        return absentCount;
    }

    /**
     * Returns an unmodifiable view of the history list.
     *
     * Callers can iterate and read the history, but cannot add or remove
     * entries directly — all mutations must go through markPresent() or
     * markAbsent() to maintain counter consistency.
     *
     * @return read-only view of the attendance history entries
     */
    public List<String> getHistory() {
        return Collections.unmodifiableList(history);
    }

    // -----------------------------------------------------------------------
    // Setters
    // -----------------------------------------------------------------------

    /**
     * Directly sets the present count.
     *
     * Intended only for pre-loading sample data during server startup.
     * Normal attendance marking must go through markPresent().
     *
     * @param presentCount the number of present entries to set
     */
    public void setPresentCount(int presentCount) {
        this.presentCount = presentCount;
    }

    /**
     * Directly sets the absent count.
     *
     * Intended only for pre-loading sample data during server startup.
     * Normal attendance marking must go through markAbsent().
     *
     * @param absentCount the number of absent entries to set
     */
    public void setAbsentCount(int absentCount) {
        this.absentCount = absentCount;
    }

    /**
     * Appends a raw history entry string to the history list.
     *
     * Intended only for pre-loading sample data during server startup.
     * The entry must follow the format: "2026-07-05 10:32 AM - P"
     *
     * @param entry the pre-formatted history entry to append
     */
    public void addHistoryEntry(String entry) {
        history.add(entry);
    }

    // -----------------------------------------------------------------------
    // toString
    // -----------------------------------------------------------------------

    /**
     * Returns a clean, multi-line summary of this student's attendance record.
     *
     * This is the string displayed in the client output area for operations
     * like "Attendance Percentage" and "Attendance History".
     *
     * Example output:
     *
     *   ════════════════════════════════════
     *   Student ID         : S001
     *   Total Classes      : 20
     *   Present            : 18
     *   Absent             : 2
     *   Attendance %       : 90.00%
     *   ════════════════════════════════════
     *   Attendance History :
     *     [1]  2026-07-05 10:32 AM - Present
     *     [2]  2026-07-06 09:15 AM - Absent
     *   ════════════════════════════════════
     */
    @Override
    public String toString() {
        String divider = "════════════════════════════════════════";
        StringBuilder sb = new StringBuilder();

        sb.append(divider).append("\n");
        sb.append(String.format("%-20s : %s%n",  "Student ID",    studentId));
        sb.append(String.format("%-20s : %d%n",  "Total Classes", getTotalClasses()));
        sb.append(String.format("%-20s : %d%n",  "Present",       presentCount));
        sb.append(String.format("%-20s : %d%n",  "Absent",        absentCount));
        sb.append(String.format("%-20s : %s%n",  "Attendance %",  getFormattedPercentage()));
        sb.append(divider).append("\n");
        sb.append("Attendance History :\n");

        if (history.isEmpty()) {
            sb.append("  No attendance records found.\n");
        } else {
            for (int i = 0; i < history.size(); i++) {
                String entry = history.get(i);
                // Expand the compact token at the end of the entry for display.
                // Entry format stored: "2026-07-05 10:32 AM - P"
                // Entry format shown:  "2026-07-05 10:32 AM - Present"
                String displayed = expandToken(entry);
                sb.append(String.format("  [%d]  %s%n", i + 1, displayed));
            }
        }

        sb.append(divider);
        return sb.toString();
    }

    // -----------------------------------------------------------------------
    // Private Helper
    // -----------------------------------------------------------------------

    /**
     * Replaces the trailing compact token in a history entry with its
     * human-readable label.
     *
     * Input:  "2026-07-05 10:32 AM - P"
     * Output: "2026-07-05 10:32 AM - Present"
     *
     * @param entry the raw history entry string
     * @return the entry with the token replaced by a full label
     */
    private String expandToken(String entry) {
        if (entry.endsWith("- " + Constants.STATUS_PRESENT)) {
            return entry.substring(0, entry.lastIndexOf(Constants.STATUS_PRESENT))
                   + Constants.LABEL_PRESENT;
        }
        if (entry.endsWith("- " + Constants.STATUS_ABSENT)) {
            return entry.substring(0, entry.lastIndexOf(Constants.STATUS_ABSENT))
                   + Constants.LABEL_ABSENT;
        }
        return entry;
    }
}
