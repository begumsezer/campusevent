package com.campusevents.backend.auth;

public class User {

    private Long id;
    private String email;
    private String passwordHash;
    private String fullName;
    private Role role;
    private boolean active;
    private String studentGroup;

    public User(Long id, String email, String passwordHash, String fullName, Role role, boolean active) {
        this(id, email, passwordHash, fullName, role, active, null);
    }

    public User(Long id, String email, String passwordHash, String fullName, Role role, boolean active, String studentGroup) {
        this.id = id;
        this.email = email;
        this.passwordHash = passwordHash;
        this.fullName = fullName;
        this.role = role;
        this.active = active;
        this.studentGroup = studentGroup;
    }

    public Long getId() { return id; }
    public String getEmail() { return email; }
    public String getPasswordHash() { return passwordHash; }
    public String getFullName() { return fullName; }
    public Role getRole() { return role; }
    public boolean isActive() { return active; }
    public String getStudentGroup() { return studentGroup; }

    public void setId(Long id) { this.id = id; }
    public void setStudentGroup(String studentGroup) { this.studentGroup = studentGroup; }
    public void deactivate() { this.active = false; }
    public void activate() { this.active = true; }
}