package Network;

import Models.UserSession;
import java.net.Socket;
import java.io.PrintWriter;
import java.io.BufferedReader;
import java.io.InputStreamReader;

/**
 * Enhanced SocketClient with user session support for concurrent access.
 * Maintains user context for all requests to enable proper session tracking.
 */
public class SocketClient {

    // Host/IP of the server. Default to localhost for backwards compatibility.
    private static String serverHost = "localhost";

    private static String currentSessionId = null;
    private static UserSession.UserType currentUserType = null;
    private static String currentUserId = null;
    private static String currentUserName = null;

    /**
     * Configure the server host/IP address.
     * This allows clients on other devices to connect to a remote server.
     * Examples: "192.168.1.10", "10.0.0.5"
     */
    public static void setServerHost(String host) {
        if (host == null || host.trim().isEmpty()) {
            serverHost = "localhost";
        } else {
            serverHost = host.trim();
        }
    }

    /**
     * Get the currently configured server host.
     */
    public static String getServerHost() {
        return serverHost;
    }

    /**
     * Set the current user session context.
     * Call this after successful login.
     */
    public static void setSession(String sessionId, UserSession.UserType userType, String userId, String userName) {
        currentSessionId = sessionId;
        currentUserType = userType;
        currentUserId = userId;
        currentUserName = userName;
    }

    /**
     * Clear the current session context.
     * Call this on logout.
     */
    public static void clearSession() {
        if (currentSessionId != null) {
            SessionManager.getInstance().removeSession(currentSessionId);
        }
        currentSessionId = null;
        currentUserType = null;
        currentUserId = null;
        currentUserName = null;
    }

    /**
     * Get current session ID.
     */
    public static String getCurrentSessionId() {
        return currentSessionId;
    }

    /**
     * Get current user type.
     */
    public static UserSession.UserType getCurrentUserType() {
        return currentUserType;
    }

    /**
     * Get current user ID.
     */
    public static String getCurrentUserId() {
        return currentUserId;
    }

    /**
     * Get current user name.
     */
    public static String getCurrentUserName() {
        return currentUserName;
    }

    /**
     * Check if there is an active session.
     */
    public static boolean hasActiveSession() {
        if (currentSessionId == null) {
            return false;
        }
        UserSession session = SessionManager.getInstance().getSession(currentSessionId);
        return session != null;
    }

    /**
     * Send XML request to server with user session context.
     * The XML will be enhanced with session information by XMLBuilder.
     */
    public static String sendRequest(String xml) {
        // Validate session before sending request
        if (currentSessionId != null) {
            UserSession session = SessionManager.getInstance().getSession(currentSessionId);
            if (session == null) {
                return "Session Error: Your session has expired. Please log in again.";
            }
        }

        try(Socket socket = new Socket(serverHost, 5000);
            PrintWriter out = new PrintWriter(socket.getOutputStream(), true);
            BufferedReader in = new BufferedReader(
                    new InputStreamReader(socket.getInputStream()))) {

            out.println(xml);

            return in.readLine();

        } catch(Exception e){
            return "Connection Error: " + e.getMessage();
        }
    }
}
