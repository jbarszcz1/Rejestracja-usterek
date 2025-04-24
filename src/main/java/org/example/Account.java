package org.example;

import java.sql.Connection;
import java.sql.PreparedStatement;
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
}
