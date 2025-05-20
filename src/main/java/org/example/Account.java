package org.example;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;

public class Account {
    private final String email;
    private final String password;

    public Account(String email, String password) {
        this.email = email;
        this.password = password;
    }

    /**
     * Adding account to accounts.
     * If successful returns true.
     */

    public boolean insert(Connection conn) {
        String sql = "INSERT INTO accounts(email, password) VALUES(?, ?)";
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, email);
            ps.setString(2, password);
            return ps.executeUpdate() == 1;
        } catch (SQLException ex) {
            System.err.println("Account.insert error: " + ex.getMessage());
            return false;
        }
    }
    public static boolean match(Connection conn, String email, String password) {
        String sql = "SELECT 1 FROM accounts WHERE email = ? AND password = ?";
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, email);
            ps.setString(2, password);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next(); // jeśli coś zwróciło, to znaczy, że login i hasło się zgadzają
            }
        } catch (SQLException e) {
            System.err.println("Resident.match error: " + e.getMessage());
        }
        return false;
    }
}
