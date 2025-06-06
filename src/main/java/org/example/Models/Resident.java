package org.example.Models;

import org.example.DAO.ResidentDAO;

import java.sql.Connection;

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
     * Deleguje wstawienie do ResidentDAO
     * @return generated user_id or null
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
}
