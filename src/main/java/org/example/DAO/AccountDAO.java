package org.example.DAO;
import org.example.Models.Account;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;

public class AccountDAO {
    private Connection connection;

    public AccountDAO(Connection connection) {
        this.connection = connection;
    }

    public Account getAccountByEmail(String email) throws SQLException {
        String sql = "SELECT email, password, user_type FROM accounts WHERE email = ?";
        try (PreparedStatement stmt = connection.prepareStatement(sql)) {
            stmt.setString(1, email);
            try(ResultSet rs = stmt.executeQuery()) {
                if (rs.next()) {
                    return new Account(
                            rs.getString("email"),
                            rs.getString("password"),
                            Account.UserType.valueOf(rs.getString("user_type").toUpperCase())
                    );
                }
            }
        }
        return null;
    }
    public boolean existsByEmail(String email) throws SQLException {
        String sql = "SELECT 1 FROM accounts WHERE email = ? LIMIT 1";
        try (PreparedStatement stmt = connection.prepareStatement(sql)) {
            stmt.setString(1, email);
            try (ResultSet rs = stmt.executeQuery()) {
                return rs.next();
            }
        }
    }


    public boolean insert(Account account) throws SQLException {
        String sql = "INSERT INTO accounts(email, password, user_type) VALUES(?, ?, ?)";
        try (PreparedStatement ps = connection.prepareStatement(sql)) {
            ps.setString(1, account.getEmail());
            ps.setString(2, account.getPassword());
            ps.setString(3, account.getUserType().name());
            return ps.executeUpdate() == 1;
        }
    }

    public int delete(Account account) throws SQLException {
        String sql = "DELETE FROM accounts WHERE email = ?";
        try(PreparedStatement ps = connection.prepareStatement(sql)) {
            ps.setString(1, account.getEmail());
            return ps.executeUpdate();

        }
    }
    public boolean update_email(String newEmail, String oldEmail) throws SQLException {
        String sql = "UPDATE accounts SET email = ? WHERE email = ?";
        try(PreparedStatement ps = connection.prepareStatement(sql)) {
            ps.setString(1, newEmail);
            ps.setString(2, oldEmail);
            return ps.executeUpdate() == 1;
        }
    }


    public void updatePassword(String email, String newHashedPassword) throws SQLException {
        String sql = "UPDATE accounts SET password = ? WHERE email = ?";
        try (PreparedStatement stmt = connection.prepareStatement(sql)) {
            stmt.setString(1, newHashedPassword);
            stmt.setString(2, email);
            stmt.executeUpdate();
        }
    }


}
