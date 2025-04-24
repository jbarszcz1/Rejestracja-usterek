package org.example;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;

public class Room {
    private final String roomName;
    private final String segmentName;
    private final int floorNumber;

    public Room(String roomName, String segmentName, int floorNumber) {
        this.roomName = roomName;
        this.segmentName = segmentName;
        this.floorNumber = floorNumber;
    }

    /**
     * Adding room to rooms.
     * @return generated room_id or null
     */
    public Integer insert(Connection conn) {
        String sql = "INSERT INTO rooms(room_name, segment_name, floor_number) VALUES(?, ?, ?) RETURNING room_id";
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, roomName);
            ps.setString(2, segmentName);
            ps.setInt(3, floorNumber);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) return rs.getInt("room_id");
            }
        } catch (SQLException e) {
            System.err.println("Room.insert error: " + e.getMessage());
        }
        return null;
    }
}
