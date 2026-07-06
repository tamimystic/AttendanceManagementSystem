package attendance.server;

import attendance.util.Constants;
import attendance.util.Logger;

import javax.swing.*;
import java.rmi.Naming;
import java.rmi.registry.LocateRegistry;
import java.rmi.server.UnicastRemoteObject;

/**
 * Server entry point.
 *
 * Startup sequence:
 *   1. Create the ServerGUI frame on the Swing EDT (via invokeAndWait).
 *   2. Start the RMI registry on the configured port.
 *   3. Instantiate AttendanceServiceImpl — this also preloads sample data.
 *   4. Bind the remote object to the registry.
 *   5. Show the GUI and update its status to RUNNING.
 *   6. Register a shutdown callback so the GUI's Shutdown button can cleanly
 *      unbind and unexport the remote object.
 *
 * Run this class to start the server:
 *   java attendance.server.AttendanceServer
 */
public class AttendanceServer {

    public static void main(String[] args) {

        // Step 1 — Create the ServerGUI on the EDT and wait for it to finish.
        // invokeAndWait blocks the main thread until the GUI is constructed,
        // so we can safely use the reference immediately after.
        final ServerGUI[] guiHolder = {null};
        try {
            SwingUtilities.invokeAndWait(() -> guiHolder[0] = new ServerGUI());
        } catch (Exception e) {
            Logger.error("Failed to create server GUI", e);
            System.exit(1);
        }

        ServerGUI gui = guiHolder[0];

        try {
            // Step 2 — Start the RMI registry on the configured port.
            // createRegistry() throws if the port is already occupied.
            LocateRegistry.createRegistry(Constants.RMI_PORT);
            Logger.info("RMI registry started on port " + Constants.RMI_PORT);

            // Step 3 — Create the remote service implementation.
            // This also preloads the five sample student records.
            final AttendanceServiceImpl impl = new AttendanceServiceImpl(gui);

            // Step 4 — Bind to the registry under the service name.
            final String serviceUrl = Constants.buildServiceUrl("localhost");
            Naming.rebind(serviceUrl, impl);
            Logger.info("Service bound: " + serviceUrl);

            // Step 5 — Update the GUI now that startup is complete.
            SwingUtilities.invokeLater(() -> {
                gui.setServerRunning(true);
                gui.appendLog("RMI registry started on port " + Constants.RMI_PORT);
                gui.appendLog("Service name      : " + Constants.SERVICE_NAME);
                gui.appendLog("Service URL       : " + serviceUrl);
                gui.appendLog("Preloaded students: S001  S002  S003  S004  S005");
                gui.appendLog("Server is ready to accept client connections.");

                // Step 6 — Register shutdown callback.
                gui.setShutdownAction(() -> {
                    try {
                        Naming.unbind(serviceUrl);
                        UnicastRemoteObject.unexportObject(impl, true);
                        Logger.info("Service unbound and unexported.");
                    } catch (Exception ex) {
                        Logger.error("Error during server shutdown", ex);
                    }
                });

                // Show the window only after everything is ready.
                gui.setVisible(true);
            });

        } catch (Exception e) {
            Logger.error("Server startup failed", e);
            SwingUtilities.invokeLater(() -> {
                JOptionPane.showMessageDialog(
                    null,
                    "Server startup failed:\n\n" + e.getMessage() + "\n\n"
                    + "Ensure port " + Constants.RMI_PORT + " is not already in use.\n"
                    + "Try: netstat -ano | findstr " + Constants.RMI_PORT,
                    "Startup Error",
                    JOptionPane.ERROR_MESSAGE
                );
                System.exit(1);
            });
        }
    }
}
