// ResidentInRoom.java
package org.example.Models;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.SQLException;

public class ResidentInRoom {
    private final int roomId;
    private final int userId;

    public ResidentInRoom(int roomId, int userId) {
        this.roomId = roomId;
        this.userId = userId;
    }

    /** Adding resident in room. */
    public boolean insert(Connection conn) {
        String sql = "INSERT INTO residents_in_rooms(room_id, user_id) VALUES(?, ?)";
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, roomId);
            ps.setInt(2, userId);
            return ps.executeUpdate() == 1;
        } catch (SQLException e) {
            System.err.println("ResidentInRoom.insert error: " + e.getMessage());
            return false;
        }
    }
}
