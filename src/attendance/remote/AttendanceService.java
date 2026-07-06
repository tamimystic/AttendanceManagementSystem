package attendance.remote;

import attendance.model.StudentAttendance;

import java.rmi.Remote;
import java.rmi.RemoteException;
import java.util.List;

/**
 * The RMI remote interface — the shared contract between client and server.
 *
 * Every method declares RemoteException because any method invoked over the
 * network can fail due to connectivity problems, independent of its own logic.
 *
 * The client never imports AttendanceServiceImpl. It only ever sees this
 * interface and the StudentAttendance model class.
 */
public interface AttendanceService extends Remote {

    /**
     * Marks attendance for a student.
     *
     * If the student ID does not exist, a new record is automatically created.
     *
     * @param studentId the unique student identifier (e.g., "S001")
     * @param status    human-readable status: "Present" or "Absent"
     * @return a confirmation message string
     * @throws RemoteException if the remote call fails
     */
    String markAttendance(String studentId, String status) throws RemoteException;

    /**
     * Retrieves the complete attendance record for a student, including full
     * history with timestamps.
     *
     * @param studentId the unique student identifier
     * @return a defensive copy of the student's attendance record
     * @throws RemoteException if the remote call fails
     */
    StudentAttendance getAttendanceHistory(String studentId) throws RemoteException;

    /**
     * Retrieves the attendance record for the purpose of calculating and
     * displaying the attendance percentage.
     *
     * Returns the same StudentAttendance object — the client decides which
     * fields to display.
     *
     * @param studentId the unique student identifier
     * @return a defensive copy of the student's attendance record
     * @throws RemoteException if the remote call fails
     */
    StudentAttendance getAttendancePercentage(String studentId) throws RemoteException;

    /**
     * Retrieves defensive copies of all student records stored on the server,
     * sorted alphabetically by student ID.
     *
     * @return a sorted list of all attendance records
     * @throws RemoteException if the remote call fails
     */
    List<StudentAttendance> getAllRecords() throws RemoteException;

    /**
     * Registers a newly connected client with the server.
     *
     * Increments the server's connected-client counter and logs the event.
     * Must be called by the client immediately after a successful RMI lookup.
     *
     * @return a welcome message from the server
     * @throws RemoteException if the remote call fails
     */
    String registerClient() throws RemoteException;

    /**
     * Unregisters a client that is about to disconnect.
     *
     * Decrements the server's connected-client counter and logs the event.
     * Should be called by the client before exiting.
     *
     * @throws RemoteException if the remote call fails
     */
    void unregisterClient() throws RemoteException;
}
