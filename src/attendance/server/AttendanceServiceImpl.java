package attendance.server;

import attendance.model.StudentAttendance;
import attendance.remote.AttendanceService;
import attendance.util.Constants;
import attendance.util.Logger;

import java.rmi.RemoteException;
import java.rmi.server.RemoteServer;
import java.rmi.server.UnicastRemoteObject;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicInteger;

/**
 * Concrete implementation of the AttendanceService remote interface.
 *
 * This object lives on the server. All clients receive a stub that forwards
 * method calls to this single instance, meaning every field here is shared
 * across all connected clients simultaneously.
 *
 * Thread safety strategy:
 *   - ConcurrentHashMap for the attendance database: fine-grained bucket-level
 *     locking means different student IDs can be updated concurrently without
 *     blocking each other.
 *   - compute() for atomic read-modify-write: no thread can interleave between
 *     reading and writing a student record under the same key.
 *   - computeIfAbsent() for safe initialisation of missing records.
 *   - AtomicInteger for the connected-client counter: lock-free, CAS-based.
 *   - ServerGUI.appendLog() is itself thread-safe (uses invokeLater internally).
 */
public class AttendanceServiceImpl extends UnicastRemoteObject implements AttendanceService {

    private static final long serialVersionUID = 1L;

    private final ConcurrentHashMap<String, StudentAttendance> attendanceDB;
    private final AtomicInteger connectedClients;
    private final ServerGUI serverGUI;

    public AttendanceServiceImpl(ServerGUI serverGUI) throws RemoteException {
        super();
        this.serverGUI = serverGUI;
        this.attendanceDB = new ConcurrentHashMap<>();
        this.connectedClients = new AtomicInteger(0);
        preloadStudents();
    }

    // -----------------------------------------------------------------------
    // Remote Method Implementations
    // -----------------------------------------------------------------------

    @Override
    public String markAttendance(String studentId, String status) throws RemoteException {
        if (studentId == null || studentId.trim().isEmpty()) {
            throw new RemoteException("Student ID cannot be empty.");
        }

        String id             = studentId.trim();
        String normalizedToken = normalizeToToken(status);
        String clientHost     = resolveClientHost();

        /*
         * compute() is atomic for the given key. While this lambda executes for
         * key "S001", no other thread can access the same key. Keys "S002",
         * "S003", etc. can still be updated concurrently by other threads.
         */
        attendanceDB.compute(id, (key, existing) -> {
            if (existing == null) {
                existing = new StudentAttendance(key);
            }
            if (Constants.STATUS_PRESENT.equals(normalizedToken)) {
                existing.markPresent();
            } else {
                existing.markAbsent();
            }
            return existing;
        });

        String label    = Constants.tokenToLabel(normalizedToken);
        String logBlock = Logger.buildRequestLog(clientHost, id, label);
        serverGUI.appendLog(logBlock);
        Logger.info("MARK | Client: " + clientHost + " | Student: " + id + " | Status: " + label);

        return "Attendance marked successfully\n"
             + "Student : " + id    + "\n"
             + "Status  : " + label;
    }

    @Override
    public StudentAttendance getAttendanceHistory(String studentId) throws RemoteException {
        if (studentId == null || studentId.trim().isEmpty()) {
            throw new RemoteException("Student ID cannot be empty.");
        }

        String id         = studentId.trim();
        String clientHost = resolveClientHost();

        /*
         * computeIfAbsent atomically inserts a new empty record only if the key
         * is absent. Safe to call from multiple threads simultaneously.
         */
        StudentAttendance live = attendanceDB.computeIfAbsent(id, StudentAttendance::new);

        // Return a defensive copy — never expose the live server object to the client.
        StudentAttendance copy = new StudentAttendance(live);

        serverGUI.appendLog(Logger.buildRequestLog(clientHost, id, "History Query"));
        Logger.info("HISTORY | Client: " + clientHost + " | Student: " + id);

        return copy;
    }

    @Override
    public StudentAttendance getAttendancePercentage(String studentId) throws RemoteException {
        if (studentId == null || studentId.trim().isEmpty()) {
            throw new RemoteException("Student ID cannot be empty.");
        }

        String id         = studentId.trim();
        String clientHost = resolveClientHost();

        StudentAttendance live = attendanceDB.computeIfAbsent(id, StudentAttendance::new);
        StudentAttendance copy = new StudentAttendance(live);

        serverGUI.appendLog(Logger.buildRequestLog(clientHost, id, "Percentage Query"));
        Logger.info("PERCENTAGE | Client: " + clientHost + " | Student: " + id);

        return copy;
    }

    @Override
    public List<StudentAttendance> getAllRecords() throws RemoteException {
        String clientHost = resolveClientHost();

        List<StudentAttendance> records = new ArrayList<>();

        // Snapshot all live records into defensive copies at this moment in time.
        attendanceDB.forEach((key, value) -> records.add(new StudentAttendance(value)));

        // Sort alphabetically so the output is deterministic.
        records.sort((a, b) -> a.getStudentId().compareTo(b.getStudentId()));

        serverGUI.appendLog(Logger.buildRequestLog(clientHost, "ALL STUDENTS", "View All Records"));
        Logger.info("VIEW_ALL | Client: " + clientHost + " | Records: " + records.size());

        return records;
    }

    @Override
    public String registerClient() throws RemoteException {
        int count     = connectedClients.incrementAndGet();
        String host   = resolveClientHost();

        serverGUI.setClientCount(count);
        serverGUI.appendLog("▶  Client connected    : " + host + "  (Active: " + count + ")");
        Logger.info("CLIENT_IN | " + host + " | Active: " + count);

        return "Connected to Attendance Server — Port " + Constants.RMI_PORT;
    }

    @Override
    public void unregisterClient() throws RemoteException {
        int count   = connectedClients.decrementAndGet();
        if (count < 0) {
            connectedClients.set(0);
            count = 0;
        }
        String host = resolveClientHost();

        serverGUI.setClientCount(count);
        serverGUI.appendLog("◀  Client disconnected : " + host + "  (Active: " + count + ")");
        Logger.info("CLIENT_OUT | " + host + " | Active: " + count);
    }

    // -----------------------------------------------------------------------
    // Preloaded Sample Data
    // -----------------------------------------------------------------------

    private void preloadStudents() {
        // Pattern arrays: 1 = Present, 0 = Absent (10 class entries each)
        attendanceDB.put("223311232", buildRecord("223311232",
            new int[]{1, 1, 0, 1, 1, 1, 0, 1, 1, 1})); // 8P, 2A → 80%

        attendanceDB.put("223311215", buildRecord("223311215",
            new int[]{1, 1, 1, 1, 0, 1, 1, 1, 1, 1})); // 9P, 1A → 90%

        Logger.info("Preloaded 2 student records into the attendance database.");
    }

    /**
     * Builds a StudentAttendance record with realistic historical timestamps
     * spread over the past N days, where N is the length of the pattern array.
     *
     * @param id      the student identifier
     * @param pattern 1 = Present, 0 = Absent for each past class day
     * @return a fully populated StudentAttendance ready for the database
     */
    private StudentAttendance buildRecord(String id, int[] pattern) {
        StudentAttendance student = new StudentAttendance(id);
        DateTimeFormatter fmt  = DateTimeFormatter.ofPattern("yyyy-MM-dd hh:mm a");
        LocalDateTime     base = LocalDateTime.now().minusDays(pattern.length);

        int present = 0, absent = 0;
        for (int i = 0; i < pattern.length; i++) {
            LocalDateTime classTime = base.plusDays(i).withHour(9).withMinute(0);
            String token = (pattern[i] == 1) ? Constants.STATUS_PRESENT : Constants.STATUS_ABSENT;
            student.addHistoryEntry(classTime.format(fmt) + " - " + token);
            if (pattern[i] == 1) present++;
            else absent++;
        }

        student.setPresentCount(present);
        student.setAbsentCount(absent);
        return student;
    }

    // -----------------------------------------------------------------------
    // Private Helpers
    // -----------------------------------------------------------------------

    /**
     * Normalises a status string from the client to the compact internal token.
     *
     * Accepts both "Present" (from the GUI combo box) and "P" (the internal
     * token) so this method is robust to either input format.
     */
    private String normalizeToToken(String status) {
        if (Constants.LABEL_PRESENT.equalsIgnoreCase(status) ||
            Constants.STATUS_PRESENT.equals(status)) {
            return Constants.STATUS_PRESENT;
        }
        return Constants.STATUS_ABSENT;
    }

    /**
     * Returns the IP address of the client making the current RMI call.
     * Falls back to "localhost" if the host cannot be determined (e.g., during
     * local testing where the client and server run in the same JVM process).
     *
     * Named resolveClientHost() (not getClientHost()) to avoid shadowing the
     * static method RemoteServer.getClientHost(), which would cause a
     * compilation error: instance method cannot override static method.
     */
    private String resolveClientHost() {
        try {
            return RemoteServer.getClientHost();
        } catch (Exception e) {
            return "localhost";
        }
    }
}
