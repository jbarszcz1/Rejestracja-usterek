package org.example.DAO;

import org.example.Models.Registration;

import java.sql.*;
import java.sql.Date;
import java.util.*;

public class RegistrationDAO {
    private final Connection connection;

    public RegistrationDAO(Connection connection) {
        this.connection = connection;
    }

    public List<Registration> getAllRegistrations() throws SQLException {
        List<Registration> registrations = new ArrayList<>();
        String sql = "SELECT registration_id, user_id, defect_name, worker_id, assigned, date, room_id, image_url, description FROM registrations";

        try (PreparedStatement stmt = connection.prepareStatement(sql);
             ResultSet rs = stmt.executeQuery()) {
            while (rs.next()) {
                registrations.add(new Registration(
                        rs.getInt("registration_id"),
                        rs.getInt("user_id"),
                        rs.getString("defect_name"),
                        rs.getObject("worker_id") != null ? rs.getInt("worker_id") : null,
                        rs.getBoolean("assigned"),
                        rs.getDate("date").toLocalDate(),
                        rs.getInt("room_id"),
                        rs.getString("image_url"),
                        rs.getString("description")
                ));
            }
        }
        return registrations;
    }

    public void deleteById(int registrationId) throws SQLException {
        String sql = "DELETE FROM registrations WHERE registration_id = ?";
        try (PreparedStatement stmt = connection.prepareStatement(sql)) {
            stmt.setInt(1, registrationId);
            stmt.executeUpdate();
        }
    }

    public void assignWorker(int registrationId, int workerId) throws SQLException {
        String sql = "UPDATE registrations SET worker_id = ?, assigned = TRUE WHERE registration_id = ?";
        try (PreparedStatement stmt = connection.prepareStatement(sql)) {
            stmt.setInt(1, workerId);
            stmt.setInt(2, registrationId);
            stmt.executeUpdate();
        }
    }

    public String getFunctionNameForDefect(String defectName) throws SQLException {
        String sql = "SELECT worker_func FROM defects WHERE defect_name = ?";
        try (PreparedStatement stmt = connection.prepareStatement(sql)) {
            stmt.setString(1, defectName);
            try (ResultSet rs = stmt.executeQuery()) {
                if (rs.next()) {
                    return rs.getString("worker_func");
                }
            }
        }
        return null;
    }

    public Registration getById(int registrationId) throws SQLException {
        String sql = "SELECT registration_id, user_id, defect_name, worker_id, assigned, date, room_id, image_url, description FROM registrations WHERE registration_id = ?";
        try (PreparedStatement stmt = connection.prepareStatement(sql)) {
            stmt.setInt(1, registrationId);
            try (ResultSet rs = stmt.executeQuery()) {
                if (rs.next()) {
                    return new Registration(
                            rs.getInt("registration_id"),
                            rs.getInt("user_id"),
                            rs.getString("defect_name"),
                            rs.getObject("worker_id") != null ? rs.getInt("worker_id") : null,
                            rs.getBoolean("assigned"),
                            rs.getDate("date").toLocalDate(),
                            rs.getInt("room_id"),
                            rs.getString("image_url"),
                            rs.getString("description")
                    );
                }
            }
        }
        return null;
    }

    // ✅ INSERT
    public void insert(Registration registration) throws SQLException {
        String sql = "INSERT INTO registrations (user_id, defect_name, worker_id, assigned, date, room_id, image_url, description) VALUES (?, ?, ?, ?, ?, ?, ?, ?)";
        try (PreparedStatement stmt = connection.prepareStatement(sql)) {
            stmt.setInt(1, registration.getUserId());
            stmt.setString(2, registration.getDefectName());

            if (registration.getWorkerId() != null) {
                stmt.setInt(3, registration.getWorkerId());
            } else {
                stmt.setNull(3, Types.INTEGER);
            }

            stmt.setBoolean(4, registration.isAssigned());
            stmt.setDate(5, Date.valueOf(registration.getDate()));
            stmt.setInt(6, registration.getRoomId());

            if (registration.getImageUrl() != null) {
                stmt.setString(7, registration.getImageUrl());
            } else {
                stmt.setNull(7, Types.VARCHAR);
            }

            stmt.setString(8, registration.getDescription());

            stmt.executeUpdate();
        }
    }

    // ✅ UPDATE
    public void update(Registration registration) throws SQLException {
        String sql = "UPDATE registrations SET user_id = ?, defect_name = ?, worker_id = ?, assigned = ?, date = ?, room_id = ?, image_url = ?, description = ? WHERE registration_id = ?";
        try (PreparedStatement stmt = connection.prepareStatement(sql)) {
            stmt.setInt(1, registration.getUserId());
            stmt.setString(2, registration.getDefectName());

            if (registration.getWorkerId() != null) {
                stmt.setInt(3, registration.getWorkerId());
            } else {
                stmt.setNull(3, Types.INTEGER);
            }

            stmt.setBoolean(4, registration.isAssigned());
            stmt.setDate(5, Date.valueOf(registration.getDate()));
            stmt.setInt(6, registration.getRoomId());

            if (registration.getImageUrl() != null) {
                stmt.setString(7, registration.getImageUrl());
            } else {
                stmt.setNull(7, Types.VARCHAR);
            }

            stmt.setString(8, registration.getDescription());
            stmt.setInt(9, registration.getRegistrationId());

            stmt.executeUpdate();
        }
    }
}
