package com.campusevents.backend.auth;

public class User {

    private Long id;
    private String email;
    private String passwordHash;
    private String fullName;
    private Role role;
    private boolean active;

    public User(Long id, String email, String passwordHash, String fullName, Role role, boolean active) {
        this.id = id;
        this.email = email;
        this.passwordHash = passwordHash;
        this.fullName = fullName;
        this.role = role;
        this.active = active;
    }

    public Long getId() { return id; }
    public String getEmail() { return email; }
    public String getPasswordHash() { return passwordHash; }
    public String getFullName() { return fullName; }
    public Role getRole() { return role; }
    public boolean isActive() { return active; }

    public void setId(Long id) { this.id = id; }
    public void deactivate() { this.active = false; }
    public void activate() { this.active = true; }
}