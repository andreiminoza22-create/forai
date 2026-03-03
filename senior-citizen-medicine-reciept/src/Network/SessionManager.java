package Network;

import Models.UserSession;
import java.util.concurrent.ConcurrentHashMap;
import java.util.UUID;

/**
 * Manages user sessions for concurrent access.
 * Thread-safe session management for multiple concurrent users.
 */
public class SessionManager {
    private static final SessionManager instance = new SessionManager();
    private final ConcurrentHashMap<String, UserSession> sessions = new ConcurrentHashMap<>();
    private static final long SESSION_TIMEOUT_MS = 24 * 60 * 60 * 1000; // 24 hours

    private SessionManager() {
        // Start cleanup thread for expired sessions
        startCleanupThread();
    }

    public static SessionManager getInstance() {
        return instance;
    }

    /**
     * Create a new session for a user.
     * @param userType Type of user (BARANGAY or ADMIN)
     * @param userId User identifier (Barangay ID or Admin username)
     * @param userName User name (Barangay Name or "Admin")
     * @return Session ID
     */
    public String createSession(UserSession.UserType userType, String userId, String userName) {
        String sessionId = UUID.randomUUID().toString();
        UserSession session = new UserSession(sessionId, userType, userId, userName);
        sessions.put(sessionId, session);
        return sessionId;
    }

    /**
     * Get a session by session ID.
     * Updates last activity timestamp.
     */
    public UserSession getSession(String sessionId) {
        UserSession session = sessions.get(sessionId);
        if (session != null && !session.isExpired(SESSION_TIMEOUT_MS)) {
            session.updateActivity();
            return session;
        }
        if (session != null) {
            sessions.remove(sessionId);
        }
        return null;
    }

    /**
     * Remove a session.
     */
    public void removeSession(String sessionId) {
        sessions.remove(sessionId);
    }

    /**
     * Get all active sessions (for monitoring/debugging).
     */
    public ConcurrentHashMap<String, UserSession> getAllSessions() {
        return new ConcurrentHashMap<>(sessions);
    }

    /**
     * Get count of active sessions.
     */
    public int getActiveSessionCount() {
        cleanupExpiredSessions();
        return sessions.size();
    }

    /**
     * Clean up expired sessions.
     */
    private void cleanupExpiredSessions() {
        sessions.entrySet().removeIf(entry -> entry.getValue().isExpired(SESSION_TIMEOUT_MS));
    }

    /**
     * Start background thread to periodically clean up expired sessions.
     */
    private void startCleanupThread() {
        Thread cleanupThread = new Thread(() -> {
            while (true) {
                try {
                    Thread.sleep(60 * 60 * 1000); // Run every hour
                    cleanupExpiredSessions();
                } catch (InterruptedException e) {
                    Thread.currentThread().interrupt();
                    break;
                }
            }
        });
        cleanupThread.setDaemon(true);
        cleanupThread.start();
    }
}
