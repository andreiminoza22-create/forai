package Models;

/**
 * Represents a user session for tracking concurrent access.
 * Supports both Barangay users and Admin users.
 */
public class UserSession {
    public enum UserType {
        BARANGAY,
        ADMIN
    }

    private final String sessionId;
    private final UserType userType;
    private final String userId; // Barangay ID or Admin username
    private final String userName; // Barangay Name or "Admin"
    private final long createdAt;
    private long lastActivity;

    public UserSession(String sessionId, UserType userType, String userId, String userName) {
        this.sessionId = sessionId;
        this.userType = userType;
        this.userId = userId;
        this.userName = userName;
        this.createdAt = System.currentTimeMillis();
        this.lastActivity = System.currentTimeMillis();
    }

    public String getSessionId() {
        return sessionId;
    }

    public UserType getUserType() {
        return userType;
    }

    public String getUserId() {
        return userId;
    }

    public String getUserName() {
        return userName;
    }

    public long getCreatedAt() {
        return createdAt;
    }

    public long getLastActivity() {
        return lastActivity;
    }

    public void updateActivity() {
        this.lastActivity = System.currentTimeMillis();
    }

    public boolean isExpired(long timeoutMs) {
        return (System.currentTimeMillis() - lastActivity) > timeoutMs;
    }

    @Override
    public String toString() {
        return String.format("Session[%s] %s (%s)", sessionId, userName, userType);
    }
}
