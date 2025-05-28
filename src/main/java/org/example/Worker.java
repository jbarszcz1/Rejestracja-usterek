package org.example;

import java.sql.*;
import java.util.ArrayList;
import java.util.List;

public class Worker {
    private final String email;
    private final String firstName;
    private final String lastName;
    private final String funcName;

    // Constructor without id - for insert or general usage
    public Worker(String email, String firstName, String lastName, String funcName) {
        this.email = email;
        this.firstName = firstName;
        this.lastName = lastName;
        this.funcName = funcName;
    }

    // Static factory method to load from ResultSet (including id)
    public static Worker fromResultSet(ResultSet rs) throws SQLException {
        Worker worker = new Worker(
                rs.getString("email"),
                rs.getString("first_name"),
                rs.getString("name"),
                rs.getString("worker_func")
        );
        // You can get worker_id via rs.getInt("worker_id") where needed without storing in object
        return worker;
    }

    // Getters
    public String getEmail() {
        return email;
    }

    public String getFirstName() {
        return firstName;
    }

    public String getLastName() {
        return lastName;
    }

    public String getFuncName() {
        return funcName;
    }

    /**
     * Add worker to DB, returns generated worker_id or null
     */
    public Integer insert(Connection conn) {
        String sql = "INSERT INTO workers(email, first_name, name, worker_func) VALUES(?, ?, ?, ?) RETURNING worker_id";
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, email);
            ps.setString(2, firstName);
            ps.setString(3, lastName);
            ps.setString(4, funcName);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) return rs.getInt("worker_id");
            }
        } catch (SQLException e) {
            System.err.println("Worker.insert error: " + e.getMessage());
        }
        return null;
    }

    /**
     * Load list of workers by function (e.g. "Plumber")
     * Returns workers without id stored, but you can get worker_id from ResultSet if needed
     */
    public static List<Worker> getWorkersByFunction(Connection conn, String funcName) {
        List<Worker> workers = new ArrayList<>();
        String sql = "SELECT worker_id, email, first_name, name, worker_func FROM workers WHERE worker_func = ? ORDER BY first_name, name";
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, funcName);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    workers.add(Worker.fromResultSet(rs));
                }
            }
        } catch (SQLException e) {
            System.err.println("Worker.getWorkersByFunction error: " + e.getMessage());
        }
        return workers;
    }

    @Override
    public String toString() {
        // Useful for combo boxes: show full name
        return firstName + " " + lastName;
    }
}
