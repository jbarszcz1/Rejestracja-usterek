package org.example;

import java.sql.*;

public class WorkerDAO {
    private final Connection connection;

    public WorkerDAO(Connection connection) {
        this.connection = connection;
    }

    public Integer insert(Worker worker) throws SQLException {
        String sql = "INSERT INTO workers(email, first_name, name, worker_func) VALUES (?, ?, ?, ?) RETURNING worker_id";
        try (PreparedStatement stmt = connection.prepareStatement(sql)) {
            stmt.setString(1, worker.getEmail());
            stmt.setString(2, worker.getFirstName());
            stmt.setString(3, worker.getLastName());
            stmt.setString(4, worker.getFuncName());

            try (ResultSet rs = stmt.executeQuery()) {
                if (rs.next()) {
                    return rs.getInt("worker_id");
                }
            }
        }
        return null;
    }

    public int fetchIdByEmail(String email) throws SQLException {
        String sql = "SELECT worker_id FROM workers WHERE email = ?";
        try (PreparedStatement stmt = connection.prepareStatement(sql)) {
            stmt.setString(1, email);
            try (ResultSet rs = stmt.executeQuery()) {
                if (rs.next()) {
                    return rs.getInt("worker_id");
                }
            }
        }
        return -1;
    }
}
