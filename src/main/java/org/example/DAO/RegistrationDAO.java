package org.example.DAO;

import org.example.Models.Registration;

import java.sql.*;
import java.util.*;

public class RegistrationDAO {
    private final Connection connection;

    public RegistrationDAO(Connection connection) {
        this.connection = connection;
    }

    public List<Registration> getAllRegistrations() throws SQLException {
        List<Registration> registrations = new ArrayList<>();
        String sql = "SELECT registration_id, user_id, defect_name, worker_id, date, room_id, image_url, description FROM registrations";

        try (PreparedStatement stmt = connection.prepareStatement(sql);
             ResultSet rs = stmt.executeQuery()) {
            while (rs.next()) {
                registrations.add(new Registration(
                        rs.getInt("registration_id"),
                        rs.getInt("user_id"),
                        rs.getString("defect_name"),
                        rs.getObject("worker_id") != null ? rs.getInt("worker_id") : null,
                        rs.getDate("date").toLocalDate(),
                        rs.getInt("room_id"),
                        rs.getString("image_url"),
                        rs.getString("description")
                ));
            }
        }
        return registrations;
    }

    // Usuwanie zgłoszenia po ID (registration_id)
    public void deleteById(int registrationId) throws SQLException {
        String sql = "DELETE FROM registrations WHERE registration_id = ?";
        try (PreparedStatement stmt = connection.prepareStatement(sql)) {
            stmt.setInt(1, registrationId);
            stmt.executeUpdate();
        }
    }

    // Przypisanie pracownika do zgłoszenia po registration_id
    public void assignWorker(int registrationId, int workerId) throws SQLException {
        String sql = "UPDATE registrations SET worker_id = ?, assigned = TRUE WHERE registration_id = ?";
        try (PreparedStatement stmt = connection.prepareStatement(sql)) {
            stmt.setInt(1, workerId);
            stmt.setInt(2, registrationId);
            stmt.executeUpdate();
        }
    }

    // Opcjonalnie: pobierz kategorię funkcji po nazwie usterki (do listy pracowników wg funkcji)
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
        String sql = "SELECT registration_id, user_id, defect_name, worker_id, date, room_id, image_url, description FROM registrations WHERE registration_id = ?";
        try (PreparedStatement stmt = connection.prepareStatement(sql)) {
            stmt.setInt(1, registrationId);
            try (ResultSet rs = stmt.executeQuery()) {
                if (rs.next()) {
                    return new Registration(
                            rs.getInt("registration_id"),
                            rs.getInt("user_id"),
                            rs.getString("defect_name"),
                            rs.getObject("worker_id") != null ? rs.getInt("worker_id") : null,
                            rs.getDate("date").toLocalDate(),
                            rs.getInt("room_id"),
                            rs.getString("image_url"),
                            rs.getString("description")
                    );
                }
            }
        }
        return null; // brak takiego zgłoszenia
    }

}
