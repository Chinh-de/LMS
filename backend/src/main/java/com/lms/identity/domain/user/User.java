package com.lms.identity.domain.user;

import com.lms.shared.kernel.Permission;

import java.util.UUID;

public class User {

    private final UUID id;
    private final Email email;
    private String displayName;
    private String passwordHash;
    private SystemRole role;
    private UserStatus status;

    private User(UUID id, Email email, String displayName, String passwordHash,
                 SystemRole role, UserStatus status) {
        this.id = id;
        this.email = email;
        this.displayName = displayName;
        this.passwordHash = passwordHash;
        this.role = role;
        this.status = status;
    }

    public static User register(UUID id, Email email, String displayName, String passwordHash,
                                SystemRole role) {
        return new User(id, email, displayName, passwordHash, role, UserStatus.ACTIVE);
    }

    /** Dựng lại từ dữ liệu đã lưu. */
    public static User restore(UUID id, Email email, String displayName, String passwordHash,
                               SystemRole role, UserStatus status) {
        return new User(id, email, displayName, passwordHash, role, status);
    }

    public void rename(String newName) {
        displayName = newName;
    }

    public void changePasswordHash(String newHash) {
        passwordHash = newHash;
    }

    public void lock() {
        status = UserStatus.LOCKED;
    }

    public void unlock() {
        status = UserStatus.ACTIVE;
    }

    public void assignRole(SystemRole newRole) {
        role = newRole;
    }

    public boolean isActive() {
        return status == UserStatus.ACTIVE;
    }

    public boolean allows(Permission permission) {
        return isActive() && role.permissions().contains(permission);
    }

    public UUID id() {
        return id;
    }

    public Email email() {
        return email;
    }

    public String displayName() {
        return displayName;
    }

    /** Dấu của mật khẩu hiện tại; token mang dấu này nên đổi mật khẩu là các token cũ hết hiệu lực. */
    public String credentialsStamp() {
        try {
            var digest = java.security.MessageDigest.getInstance("SHA-256")
                    .digest(passwordHash.getBytes(java.nio.charset.StandardCharsets.UTF_8));
            return java.util.HexFormat.of().formatHex(digest, 0, 8);
        } catch (java.security.NoSuchAlgorithmException e) {
            throw new IllegalStateException(e);
        }
    }

    public String passwordHash() {
        return passwordHash;
    }

    public SystemRole role() {
        return role;
    }

    public UserStatus status() {
        return status;
    }
}
