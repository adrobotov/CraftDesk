package org.avdrobotov.workshop.auth;

/**
 * Текущая сессия авторизованного пользователя.
 */
public record Session(int userId, String login, String fullName, String roleName) {

    public boolean isAdmin() {
        return "ADMIN".equals(roleName);
    }

    public boolean isManager() {
        return "MANAGER".equals(roleName);
    }

    public boolean isMaster() {
        return "MASTER".equals(roleName);
    }
}
