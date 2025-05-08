package org.example;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Types;

public class Resident {
    private final String email;
    private final String firstName;
    private final String lastName;
    private final Integer roomId;

    public Resident(String email, String firstName, String lastName, Integer roomId) {
        this.email = email;
        this.firstName = firstName;
        this.lastName = lastName;
        this.roomId = roomId;
    }

    /**
     * Adding resident to residents.
     * @return generated user_id or null
     */
    public Integer insert(Connection conn) {
        String sql = "INSERT INTO residents(email, first_name, name, room_id) VALUES(?, ?, ?, ?) RETURNING user_id";
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, email);
            ps.setString(2, firstName);
            ps.setString(3, lastName);
            if (roomId != null) ps.setInt(4, roomId);
            else ps.setNull(4, Types.INTEGER);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) return rs.getInt("user_id");
            }
        } catch (SQLException e) {
            System.err.println("Resident.insert error: " + e.getMessage());
        }
        return null;
    }
}
