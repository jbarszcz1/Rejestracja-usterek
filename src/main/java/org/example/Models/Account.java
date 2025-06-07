package org.example.Models;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;

public class Account {
    public enum UserType {
        ADMIN, RESIDENT, WORKER
    }

    private final String email;
    private final String password;
    private final UserType userType;

    public Account(String email, String password, UserType userType) {
        this.email = email;
        this.password = password;
        this.userType = userType;
    }

    public String getEmail() {
        return email;
    }
    public String getPassword() {
        return password;
    }
    public UserType getUserType() {
        return userType;
    }

    public static Account.UserType getUserTypeIfMatch(Connection conn, String email, String password) {
        String sql = "SELECT user_type FROM accounts WHERE email = ? AND password = ?";
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, email);
            ps.setString(2, password); // In production, use hashed password!
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    String typeStr = rs.getString("user_type");
                    return Account.UserType.valueOf(typeStr);
                }
            }
        } catch (SQLException e) {
            System.err.println("Account.getUserTypeIfMatch error: " + e.getMessage());
        }
        return null;
    }

}
