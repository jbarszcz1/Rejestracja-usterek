package org.example.Models;

import org.example.DAO.RoomDAO;

import java.sql.Connection;

public class Room {
    private final String roomName;
    private final String segment;
    private final int floorNumber;

    public Room(String roomName, String segment, int floorNumber) {
        this.roomName = roomName;
        this.segment = segment;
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
     * Delegates insertion to RoomDAO.
     *
     * @return
     */
    public Integer insert(Connection conn) {
        try {
            RoomDAO dao = new RoomDAO(conn);
            dao.insert(this);
        } catch (Exception e) {
            System.err.println("Room.insert error: " + e.getMessage());
        }
        return null;
    }

    /**
     * Fetch room_id by room name.
     * @return room_id or -1 on failure
     */
    public static int fetchIdByName(Connection conn, String roomName) {
        try {
            RoomDAO dao = new RoomDAO(conn);
            return dao.getRoomIdByName(roomName);
        } catch (Exception e) {
            System.err.println("Room.fetchIdByName error: " + e.getMessage());
            return -1;
        }
    }
}
