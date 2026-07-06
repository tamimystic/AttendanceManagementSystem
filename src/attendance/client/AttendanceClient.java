package attendance.client;

import attendance.model.StudentAttendance;
import attendance.remote.AttendanceService;
import attendance.util.Constants;
import attendance.util.Logger;

import java.rmi.Naming;
import java.rmi.RemoteException;
import java.util.List;

/**
 * RMI client wrapper.
 *
 * Encapsulates all network-level concerns — registry lookup, stub management,
 * client registration/deregistration, and exception translation.
 *
 * ClientGUI never calls RMI methods directly. It always goes through this
 * class, which means the GUI is completely decoupled from RMI details.
 *
 * Every public method (except isConnected / getServerHost) throws Exception
 * so that SwingWorker.doInBackground() can catch and relay errors to the GUI.
 */
public class AttendanceClient {

    private AttendanceService service;
    private String serverHost;

    public AttendanceClient() {
        this.serverHost = Constants.DEFAULT_SERVER_HOST;
    }

    // -----------------------------------------------------------------------
    // Connection management
    // -----------------------------------------------------------------------

    /**
     * Looks up the remote service in the RMI registry and registers this
     * client with the server.
     *
     * @param host the server hostname or IP address
     * @return the welcome message returned by the server
     * @throws Exception if the registry lookup fails or the server is unreachable
     */
    public String connect(String host) throws Exception {
        this.serverHost = host.trim();
        String url = Constants.buildServiceUrl(this.serverHost);
        Logger.info("Attempting connection to: " + url);
        service = (AttendanceService) Naming.lookup(url);
        String response = service.registerClient();
        Logger.info("Connection established. Server response: " + response);
        return response;
    }

    /**
     * Notifies the server that this client is disconnecting, then clears the
     * local service reference.
     *
     * Safe to call even when not connected — in that case it does nothing.
     */
    public void disconnect() {
        if (service == null) {
            return;
        }
        try {
            service.unregisterClient();
            Logger.info("Disconnected from server at " + serverHost);
        } catch (RemoteException e) {
            // Server may already be down — log and continue.
            Logger.error("Error during disconnect (server may be down)", e);
        } finally {
            service = null;
        }
    }

    // -----------------------------------------------------------------------
    // Remote method proxies
    // -----------------------------------------------------------------------

    /**
     * Marks attendance for the specified student.
     *
     * @param studentId unique student identifier
     * @param status    "Present" or "Absent" (the label from the GUI combo box)
     * @return the server confirmation message
     * @throws Exception on network failure or server-side error
     */
    public String markAttendance(String studentId, String status) throws Exception {
        ensureConnected();
        return service.markAttendance(studentId, status);
    }

    /**
     * Retrieves the full attendance history for the specified student.
     *
     * @param studentId unique student identifier
     * @return a defensive copy of the student's attendance record
     * @throws Exception on network failure or server-side error
     */
    public StudentAttendance getAttendanceHistory(String studentId) throws Exception {
        ensureConnected();
        return service.getAttendanceHistory(studentId);
    }

    /**
     * Retrieves the attendance record needed to calculate and display the
     * attendance percentage.
     *
     * @param studentId unique student identifier
     * @return a defensive copy of the student's attendance record
     * @throws Exception on network failure or server-side error
     */
    public StudentAttendance getAttendancePercentage(String studentId) throws Exception {
        ensureConnected();
        return service.getAttendancePercentage(studentId);
    }

    /**
     * Retrieves attendance records for all students on the server.
     *
     * @return a sorted list of defensive copies of all student records
     * @throws Exception on network failure or server-side error
     */
    public List<StudentAttendance> getAllRecords() throws Exception {
        ensureConnected();
        return service.getAllRecords();
    }

    // -----------------------------------------------------------------------
    // State accessors
    // -----------------------------------------------------------------------

    /** Returns true if a successful connection has been established. */
    public boolean isConnected() {
        return service != null;
    }

    /** Returns the hostname of the server this client last connected to. */
    public String getServerHost() {
        return serverHost;
    }

    // -----------------------------------------------------------------------
    // Private helpers
    // -----------------------------------------------------------------------

    private void ensureConnected() {
        if (service == null) {
            throw new IllegalStateException(
                "Not connected to server. Please click 'Connect' first.");
        }
    }
}
