// src/main/java/org/example/Room.java
package org.example.Models;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Types;

public class Room {
    private final String roomName;
    private final String segment;    // now an Integer (nullable)
    private final int floorNumber;

    public Room(String roomName, String segment, Integer floorNumber) {
        this.roomName   = roomName;
        this.segment    = segment;
        this.floorNumber = floorNumber;
    }
    public String getRoomName() {
        return roomName;
    }

    public String getSegment() {
        return segment;
    }

    public int getFloorNumber() {
        return floorNumber;
    }

    /**
     * Inserts into rooms(room_name, segment_name, floor_number).
     * @return generated room_id or null on failure
     */
    public Integer insert(Connection conn) {
        String sql = "INSERT INTO rooms(room_name, segment_name, floor_number) " +
                "VALUES(?, ?, ?) RETURNING room_id";
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, roomName);
            if (segment != null) {
                ps.setString(2, segment);
            } else {
                ps.setNull(2, Types.INTEGER);
            }
            ps.setInt(3, floorNumber);

            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    return rs.getInt("room_id");
                }
            }
        } catch (SQLException e) {
            System.err.println("Room.insert error: " + e.getMessage());
        }
        return null;
    }
}
