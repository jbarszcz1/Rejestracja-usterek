package org.example.Models;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Types;
import java.time.LocalDate;

public class Registration {
    private final int userId;
    private final String defectName;
    private final Integer workerId;
    private final LocalDate date;
    private final int roomId;
    private final String imageUrl;
    private final String description;

    public Registration(int userId,
                        String defectName,
                        Integer workerId,
                        LocalDate date,
                        int roomId,
                        String imageUrl,
                        String description) {
        this.userId = userId;
        this.defectName = defectName;
        this.workerId = workerId;
        this.date = date;
        this.roomId = roomId;
        this.imageUrl = imageUrl;
        this.description = description;
    }

    /**
     * Adding registration to registrations.
     * @return generated registration_id or null
     */
    public Integer insert(Connection conn) {
        String sql = """
            INSERT INTO registrations(
              user_id, defect_name, worker_id, date, room_id, image_url, description
            ) VALUES(?, ?, ?, ?, ?, ?, ?) RETURNING registration_id
        """;
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, userId);
            ps.setString(2, defectName);
            if (workerId != null) ps.setInt(3, workerId);
            else ps.setNull(3, Types.INTEGER);
            ps.setDate(4, java.sql.Date.valueOf(date));
            ps.setInt(5, roomId);
            ps.setString(6, imageUrl);
            ps.setString(7, description);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) return rs.getInt("registration_id");
            }
        } catch (SQLException e) {
            System.err.println("Registration.insert error: " + e.getMessage());
        }
        return null;
    }
}
