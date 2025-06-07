package org.example.Models;

import java.sql.*;
import java.time.LocalDate;

public class Registration {
    private Integer registrationId;  // usunięto final, bo potrzebujemy setter
    private int userId;
    private String defectName;
    private Integer workerId;
    private boolean assigned;
    private LocalDate date;
    private int roomId;
    private String imageUrl;
    private String description;

    // Konstruktor z registrationId (np. do odczytu z bazy)
    public Registration(Integer registrationId,
                        int userId,
                        String defectName,
                        Integer workerId,
                        boolean assigned,
                        LocalDate date,
                        int roomId,
                        String imageUrl,
                        String description) {
        this.registrationId = registrationId;
        this.userId = userId;
        this.defectName = defectName;
        this.workerId = workerId;
        this.assigned = assigned;
        this.date = date;
        this.roomId = roomId;
        this.imageUrl = imageUrl;
        this.description = description;
    }

    // Konstruktor bez registrationId (np. do nowego zgłoszenia przed insert)
    public Registration(int userId,
                        String defectName,
                        Integer workerId,
                        boolean assigned,
                        LocalDate date,
                        int roomId,
                        String imageUrl,
                        String description) {
        this(null, userId, defectName, workerId, assigned, date, roomId, imageUrl, description);
    }

    // Gettery
    public Integer getRegistrationId() {
        return registrationId;
    }
    public int getUserId() {
        return userId;
    }
    public String getDefectName() {
        return defectName;
    }
    public Integer getWorkerId() {
        return workerId;
    }
    public boolean isAssigned() {
        return assigned;
    }
    public LocalDate getDate() {
        return date;
    }
    public int getRoomId() {
        return roomId;
    }
    public String getImageUrl() {
        return imageUrl;
    }
    public String getDescription() {
        return description;
    }

    // Settery
    public void setRegistrationId(Integer registrationId) {
        this.registrationId = registrationId;
    }
    public void setUserId(int userId) {
        this.userId = userId;
    }
    public void setDefectName(String defectName) {
        this.defectName = defectName;
    }
    public void setWorkerId(Integer workerId) {
        this.workerId = workerId;
    }
    public void setAssigned(boolean assigned) {
        this.assigned = assigned;
    }
    public void setDate(LocalDate date) {
        this.date = date;
    }
    public void setRoomId(int roomId) {
        this.roomId = roomId;
    }
    public void setImageUrl(String imageUrl) {
        this.imageUrl = imageUrl;
    }
    public void setDescription(String description) {
        this.description = description;
    }

    /**
     * Insert registration to DB, returns generated registration_id or null.
     */
    public Integer insert(Connection conn) {
        String sql = """
            INSERT INTO registrations(
              user_id, defect_name, worker_id, assigned, date, room_id, image_url, description
            ) VALUES(?, ?, ?, ?, ?, ?, ?, ?) RETURNING registration_id
        """;
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, userId);
            ps.setString(2, defectName);
            if (workerId != null) ps.setInt(3, workerId);
            else ps.setNull(3, Types.INTEGER);
            ps.setBoolean(4, assigned);
            ps.setDate(5, Date.valueOf(date));
            ps.setInt(6, roomId);
            ps.setString(7, imageUrl);
            ps.setString(8, description);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    return rs.getInt("registration_id");
                }
            }
        } catch (SQLException e) {
            System.err.println("Registration.insert error: " + e.getMessage());
        }
        return null;
    }

    /**
     * Update existing registration in DB, returns true if success.
     */
    public boolean update(Connection conn) {
        if (registrationId == null) {
            throw new IllegalStateException("Cannot update Registration without ID");
        }
        String sql = """
            UPDATE registrations SET
              user_id = ?,
              defect_name = ?,
              worker_id = ?,
              assigned = ?,
              date = ?,
              room_id = ?,
              image_url = ?,
              description = ?
            WHERE registration_id = ?
        """;
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, userId);
            ps.setString(2, defectName);
            if (workerId != null) ps.setInt(3, workerId);
            else ps.setNull(3, Types.INTEGER);
            ps.setBoolean(4, assigned);
            ps.setDate(5, Date.valueOf(date));
            ps.setInt(6, roomId);
            ps.setString(7, imageUrl);
            ps.setString(8, description);
            ps.setInt(9, registrationId);
            int rowsUpdated = ps.executeUpdate();
            return rowsUpdated > 0;
        } catch (SQLException e) {
            System.err.println("Registration.update error: " + e.getMessage());
            return false;
        }
    }
}
