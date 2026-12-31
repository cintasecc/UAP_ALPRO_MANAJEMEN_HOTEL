package model;

import model.Enums.*;

/** Akun pengguna (Admin, Receptionist, Customer). Password hanya disimpan sebagai hash + salt. */
public class User {
    private String id;
    private String fullName;
    private String email;
    private String phone;
    private String address;
    private String passwordHash;
    private String salt;
    private Role role;

    public User(String id, String fullName, String email, String phone, String address,
                String passwordHash, String salt, Role role) {
        this.id = id; this.fullName = fullName; this.email = email; this.phone = phone;
        this.address = address; this.passwordHash = passwordHash; this.salt = salt; this.role = role;
    }

    public String getId() { return id; }
    public String getFullName() { return fullName; }
    public String getEmail() { return email; }
    public String getPhone() { return phone; }
    public String getAddress() { return address; }
    public String getPasswordHash() { return passwordHash; }
    public String getSalt() { return salt; }
    public Role getRole() { return role; }
    public void setFullName(String v) { fullName = v; }
    public void setEmail(String v) { email = v; }
    public void setPhone(String v) { phone = v; }
    public void setAddress(String v) { address = v; }
    public void setPasswordHash(String v) { passwordHash = v; }
    public void setSalt(String v) { salt = v; }

    @Override public String toString() { return id + " - " + fullName + " (" + role + ")"; }
}
