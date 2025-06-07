package org.example.DAO;

import org.example.Models.Resident;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Types;
import java.util.List;
import java.util.ArrayList;


public class ResidentDAO {
    private final Connection connection;

    public ResidentDAO(Connection connection) {
        this.connection = connection;
    }

    public Resident getResidentByEmail(String email) throws SQLException {
        String sql = "SELECT email, first_name, name, room_id FROM residents WHERE email = ?";
        try (PreparedStatement stmt = connection.prepareStatement(sql)) {
            stmt.setString(1, email);
            try (ResultSet rs = stmt.executeQuery()) {
                if (rs.next()) {
                    return new Resident(
                            rs.getString("email"),
                            rs.getString("first_name"),
                            rs.getString("name"),
                            rs.getObject("room_id") != null ? rs.getInt("room_id") : null
                    );
                }
            }
        }
        return null;
    }

    public boolean existsByEmail(String email) throws SQLException {
        String sql = "SELECT 1 FROM residents WHERE email = ? LIMIT 1";
        try (PreparedStatement stmt = connection.prepareStatement(sql)) {
            stmt.setString(1, email);
            try (ResultSet rs = stmt.executeQuery()) {
                return rs.next();
            }
        }
    }

    public Integer insert(Resident resident) throws SQLException {
        String sql = "INSERT INTO residents(email, first_name, name, room_id) VALUES (?, ?, ?, ?) RETURNING user_id";
        try (PreparedStatement stmt = connection.prepareStatement(sql)) {
            stmt.setString(1, resident.getEmail());
            stmt.setString(2, resident.getFirstName());
            stmt.setString(3, resident.getLastName());
            if (resident.getRoomId() != null) {
                stmt.setInt(4, resident.getRoomId());
            } else {
                stmt.setNull(4, Types.INTEGER);
            }
            try (ResultSet rs = stmt.executeQuery()) {
                if (rs.next()) {
                    return rs.getInt("user_id");
                }
            }
        }
        return null;
    }

    public List<Resident> getAllResidents() throws SQLException {
        List<Resident> residents = new ArrayList<>();
        String sql = "SELECT email, first_name, name, room_id FROM residents";

        try (PreparedStatement stmt = connection.prepareStatement(sql);
             ResultSet rs = stmt.executeQuery()) {

            while (rs.next()) {
                Resident resident = new Resident(
                        rs.getString("email"),
                        rs.getString("first_name"),
                        rs.getString("name"),
                        rs.getObject("room_id") != null ? rs.getInt("room_id") : null
                );
                residents.add(resident);
            }
        }

        return residents;
    }

    public void deleteByEmail(String email) throws SQLException {
        String sql = "DELETE FROM residents WHERE email = ?";
        try (PreparedStatement stmt = connection.prepareStatement(sql)) {
            stmt.setString(1, email);
            stmt.executeUpdate();
        }
    }

    public void update(Resident resident) throws SQLException {
        String sql = "UPDATE residents SET first_name = ?, name = ?, room_id = ? WHERE email = ?";
        try (PreparedStatement stmt = connection.prepareStatement(sql)) {
            stmt.setString(1, resident.getFirstName());
            stmt.setString(2, resident.getLastName());
            if (resident.getRoomId() != null) {
                stmt.setInt(3, resident.getRoomId());
            } else {
                stmt.setNull(3, Types.INTEGER);
            }
            stmt.setString(4, resident.getEmail());
            stmt.executeUpdate();
        }
    }
    public String getEmailByUserId(int userId) throws SQLException {
        String sql = "SELECT email FROM residents WHERE user_id = ?";
        try (PreparedStatement ps = connection.prepareStatement(sql)) {
            ps.setInt(1, userId);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    return rs.getString("email");
                } else {
                    throw new SQLException("Nie znaleziono mieszkańca o ID: " + userId);
                }
            }
        }
    }

    public int getUserIdByEmail(String email) throws SQLException {
        String sql = "SELECT user_id FROM residents WHERE email = ?";
        try (PreparedStatement ps = connection.prepareStatement(sql)) {
            ps.setString(1, email);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    return rs.getInt("user_id");
                } else {
                    throw new SQLException("Nie znaleziono mieszkańca o emailu: " + email);
                }
            }
        }
    }
}
