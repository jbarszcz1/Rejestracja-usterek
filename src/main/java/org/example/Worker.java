package org.example;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;

public class Worker {
    private final String email;
    private final String firstName;
    private final String lastName;
    private final String funcName;

    public Worker(String email, String firstName, String lastName, String funcName) {
        this.email = email;
        this.firstName = firstName;
        this.lastName = lastName;
        this.funcName = funcName;
    }

    /**
     * Adding worker to workers.
     * @return generated worker_id or null
     */
    public Integer insert(Connection conn) {
        String sql = "INSERT INTO workers(email, first_name, name, worker_func) VALUES(?, ?, ?, ?) RETURNING worker_id";
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, email);
            ps.setString(2, firstName);
            ps.setString(3, lastName);
            ps.setString(4, funcName);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) return rs.getInt("worker_id");
            }
        } catch (SQLException e) {
            System.err.println("Worker.insert error: " + e.getMessage());
        }
        return null;
    }
    public static int fetchIdByEmail(Connection conn, String email) {
        String sql = "SELECT worker_id FROM workers WHERE email = ?";
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, email);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) return rs.getInt("worker_id");
            }
        } catch (SQLException e) {
            System.err.println("Worker.fetchIdByEmail error: " + e.getMessage());
        }
        return -1;
    }

}
