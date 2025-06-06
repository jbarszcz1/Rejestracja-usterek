package org.example.DAO;

import org.example.Models.Room;

import java.sql.*;
import java.util.*;

public class RoomDAO {
    private final Connection connection;

    public RoomDAO(Connection connection) {
        this.connection = connection;
    }

    public List<Room> getAllRooms() throws SQLException {
        List<Room> rooms = new ArrayList<>();
        String sql = "SELECT room_name, segment_name, floor_number FROM rooms";

        try (PreparedStatement stmt = connection.prepareStatement(sql);
             ResultSet rs = stmt.executeQuery()) {
            while (rs.next()) {
                rooms.add(new Room(
                        rs.getString("room_name"),
                        rs.getObject("segment_name") != null ? rs.getString("segment_name") : null,
                        rs.getInt("floor_number")
                ));
            }
        }
        return rooms;
    }

    public void insert(Room room) throws SQLException {
        String sql = "INSERT INTO rooms (room_name, segment_name, floor_number) VALUES (?, ?, ?)";
        try (PreparedStatement stmt = connection.prepareStatement(sql)) {
            stmt.setString(1, room.getRoomName());
            if (room.getSegment() != null) {
                stmt.setString(2, room.getSegment());
            } else {
                stmt.setNull(2, Types.INTEGER);
            }
            stmt.setInt(3, room.getFloorNumber());
            stmt.executeUpdate();
        }
    }

    public void update(Room room) throws SQLException {
        String sql = "UPDATE rooms SET segment_name = ?, floor_number = ? WHERE room_name = ?";
        try (PreparedStatement stmt = connection.prepareStatement(sql)) {
            if (room.getSegment() != null) {
                stmt.setString(1, room.getSegment());
            } else {
                stmt.setNull(1, Types.INTEGER);
            }
            stmt.setInt(2, room.getFloorNumber());
            stmt.setString(3, room.getRoomName());
            stmt.executeUpdate();
        }
    }

    public void deleteByRoomName(String roomName) throws SQLException {
        String sql = "DELETE FROM rooms WHERE room_name = ?";
        try (PreparedStatement stmt = connection.prepareStatement(sql)) {
            stmt.setString(1, roomName);
            stmt.executeUpdate();
        }
    }

    public String getRoomNameById(int roomId) throws SQLException {
        String sql = "SELECT room_name FROM rooms WHERE room_id = ?";
        try (PreparedStatement ps = connection.prepareStatement(sql)) {
            ps.setInt(1, roomId);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    return rs.getString("room_name");
                } else {
                    throw new SQLException("Nie znaleziono pokoju o ID: " + roomId);
                }
            }
        }
    }

    public int getRoomIdByName(String name) throws SQLException {
        String sql = "SELECT room_id FROM rooms WHERE room_name = ?";
        try (PreparedStatement ps = connection.prepareStatement(sql)) {
            ps.setString(1, name);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    return rs.getInt("room_id");
                } else {
                    throw new SQLException("Nie znaleziono pokoju o nazwie: " + name);
                }
            }
        }
    }

}
