package org.example.Models;

import org.example.DAO.ResidentDAO;

import java.sql.Connection;

public class Resident {
    private final String email;
    private final String firstName;
    private final String lastName;
    private final Integer roomId;  // Nullable

    public Resident(String email, String firstName, String lastName, Integer roomId) {
        this.email = email;
        this.firstName = firstName;
        this.lastName = lastName;
        this.roomId = roomId;
    }

    public String getEmail() {
        return email;
    }

    public String getFirstName() {
        return firstName;
    }

    public String getLastName() {
        return lastName;
    }

    public Integer getRoomId() {
        return roomId;
    }

    /**
     * Delegates insertion to ResidentDAO.
     * @return user_id or null on failure
     */
    public Integer insert(Connection conn) {
        try {
            ResidentDAO dao = new ResidentDAO(conn);
            return dao.insert(this);
        } catch (Exception e) {
            System.err.println("Resident.insert error: " + e.getMessage());
            return null;
        }
    }

    /**
     * Fetch user_id by email.
     * @return user_id or -1 on failure
     */
    public static int fetchIdByEmail(Connection conn, String email) {
        try {
            ResidentDAO dao = new ResidentDAO(conn);
            return dao.getUserIdByEmail(email);
        } catch (Exception e) {
            System.err.println("Resident.fetchIdByEmail error: " + e.getMessage());
            return -1;
        }
    }
}
