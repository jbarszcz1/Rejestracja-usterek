package org.example.DAO;

import org.example.Models.Resident;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Types;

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

}
