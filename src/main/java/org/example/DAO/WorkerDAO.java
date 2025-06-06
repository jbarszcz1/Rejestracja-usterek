// === WorkerDAO.java ===
package org.example.DAO;

import org.example.Models.Worker;
import org.example.Models.WorkerFunction;

import java.security.MessageDigest;
import java.security.SecureRandom;
import java.sql.*;
import java.util.ArrayList;
import java.util.Base64;
import java.util.List;

public class WorkerDAO {
    private final Connection conn;

    public WorkerDAO(Connection conn) {
        this.conn = conn;
    }

    public List<Object[]> loadRegistrations(int workerId, boolean completedOnly) {
        List<Object[]> results = new ArrayList<>();
        String sql = "SELECT r.date, r.defect_name, r.description, rm.room_name, res.first_name, res.name, r.completed, r.image_url " +
                "FROM registrations r " +
                "JOIN rooms rm ON r.room_id = rm.room_id " +
                "JOIN residents res ON r.user_id = res.user_id " +
                "WHERE r.worker_id = ?" + (completedOnly ? " AND r.completed = TRUE" : " AND r.completed = FALSE");

        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, workerId);
            ResultSet rs = ps.executeQuery();
            while (rs.next()) {
                String date = rs.getDate("date").toString();
                String defect = rs.getString("defect_name");
                String desc = rs.getString("description");
                String room = rs.getString("room_name");
                String resident = rs.getString("first_name") + " " + rs.getString("name");
                boolean completed = rs.getBoolean("completed");
                String status = completed ? "Zakończone" : "W toku";
                String image = rs.getString("image_url");
                results.add(new Object[]{date, defect, desc, room, resident, status, image});
            }
        } catch (SQLException e) {
            e.printStackTrace();
        }

        return results;
    }

    public List<String[]> getWorkerAccountDetails(int workerId) {
        List<String[]> details = new ArrayList<>();
        String sql = "SELECT first_name, name, email, worker_func FROM workers WHERE worker_id = ?";
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, workerId);
            ResultSet rs = ps.executeQuery();
            if (rs.next()) {
                details.add(new String[]{"Imię", rs.getString("first_name")});
                details.add(new String[]{"Nazwisko", rs.getString("name")});
                details.add(new String[]{"Email", rs.getString("email")});
                details.add(new String[]{"Specjalizacja", rs.getString("worker_func")});
            }
        } catch (SQLException e) {
            e.printStackTrace();
        }
        return details;
    }

    public boolean markAsCompleted(int workerId, String defect, String date, String roomName) {
        String findSql = "SELECT r.registration_id FROM registrations r " +
                "JOIN rooms rm ON r.room_id = rm.room_id " +
                "WHERE r.worker_id = ? AND r.defect_name = ? AND r.date = ? AND rm.room_name = ? LIMIT 1";

        try (PreparedStatement ps = conn.prepareStatement(findSql)) {
            ps.setInt(1, workerId);
            ps.setString(2, defect);
            ps.setDate(3, java.sql.Date.valueOf(date));
            ps.setString(4, roomName);

            System.out.println("[DEBUG][SQL] Szukanie ID zgłoszenia dla: " + defect + ", " + date + ", " + roomName);

            ResultSet rs = ps.executeQuery();
            if (rs.next()) {
                int regId = rs.getInt("registration_id");

                String updateSql = "UPDATE registrations SET completed = TRUE WHERE registration_id = ?";
                try (PreparedStatement upd = conn.prepareStatement(updateSql)) {
                    upd.setInt(1, regId);
                    boolean success = upd.executeUpdate() == 1;
                    System.out.println("[DEBUG][SQL] Oznaczono jako zakończone? " + success);
                    return success;
                }
            } else {
                System.out.println("[DEBUG][SQL] Nie znaleziono zgłoszenia do oznaczenia.");
            }
        } catch (SQLException e) {
            e.printStackTrace();
        }

        return false;
    }


    public String getWorkerEmail(int workerId) {
        String sql = "SELECT email FROM workers WHERE worker_id = ?";
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, workerId);
            ResultSet rs = ps.executeQuery();
            if (rs.next()) return rs.getString("email");
        } catch (SQLException e) {
            e.printStackTrace();
        }
        return "";
    }

    public boolean updateWorkerPassword(int workerId, String currentPassword, String newPassword) {
        String getSql = "SELECT password FROM accounts WHERE email = (SELECT email FROM workers WHERE worker_id = ?)";
        try (PreparedStatement getStmt = conn.prepareStatement(getSql)) {
            getStmt.setInt(1, workerId);
            ResultSet rs = getStmt.executeQuery();
            if (rs.next()) {
                String stored = rs.getString("password");
                if (!verifyPassword(currentPassword, stored)) return false;

                String hashed = hashPassword(newPassword);
                String updateSql = "UPDATE accounts SET password = ? WHERE email = (SELECT email FROM workers WHERE worker_id = ?)";
                try (PreparedStatement upd = conn.prepareStatement(updateSql)) {
                    upd.setString(1, hashed);
                    upd.setInt(2, workerId);
                    return upd.executeUpdate() == 1;
                }
            }
        } catch (Exception e) {
            e.printStackTrace();
        }
        return false;
    }

    private boolean verifyPassword(String inputPassword, String storedPassword) throws Exception {
        if (storedPassword.contains(":")) {
            String[] parts = storedPassword.split(":");
            byte[] salt = Base64.getDecoder().decode(parts[0]);
            MessageDigest md = MessageDigest.getInstance("SHA-256");
            md.update(salt);
            byte[] hash = md.digest(inputPassword.getBytes("UTF-8"));
            return Base64.getEncoder().encodeToString(hash).equals(parts[1]);
        }
        return inputPassword.equals(storedPassword);
    }

    private String hashPassword(String password) throws Exception {
        byte[] salt = new byte[16];
        new SecureRandom().nextBytes(salt);
        MessageDigest md = MessageDigest.getInstance("SHA-256");
        md.update(salt);
        byte[] hash = md.digest(password.getBytes("UTF-8"));
        return Base64.getEncoder().encodeToString(salt) + ":" + Base64.getEncoder().encodeToString(hash);
    }
    public int insert(Worker worker) throws SQLException {
        String sql = "INSERT INTO workers (email, first_name, name, worker_func) VALUES (?, ?, ?, ?)";
        try (PreparedStatement ps = conn.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            ps.setString(1, worker.getEmail());
            ps.setString(2, worker.getFirstName());
            ps.setString(3, worker.getLastName());
            ps.setString(4, worker.getFuncName());
            ps.executeUpdate();

            ResultSet rs = ps.getGeneratedKeys();
            if (rs.next()) {
                return rs.getInt(1);  // zwraca worker_id
            }
        }
        return -1;
    }

    public int fetchIdByEmail(String email) {
        String sql = "SELECT worker_id FROM workers WHERE email = ?";
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, email);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) return rs.getInt("worker_id");
            }
        } catch (SQLException e) {
            e.printStackTrace();
        }
        return -1;
    }

    public String getWorkerNameById(int workerId) throws SQLException {
        String sql = "SELECT first_name FROM workers WHERE worker_id = ?";
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, workerId);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    return rs.getString("first_name");
                } else {
                    throw new SQLException("Nie znaleziono pracownika o ID: " + workerId);
                }
            }
        }
    }

    public List<Worker> getAllWorkers() throws SQLException {
        List<Worker> workers = new ArrayList<>();
        String sql = "SELECT email, first_name, name, worker_func FROM workers";

        try (PreparedStatement stmt = conn.prepareStatement(sql);
             ResultSet rs = stmt.executeQuery()) {
            while (rs.next()) {
                Worker w = new Worker(
                        rs.getString("email"),
                        rs.getString("first_name"),
                        rs.getString("name"),
                        rs.getString("worker_func")
                );
                workers.add(w);
            }
        }

        return workers;
    }

    public List<WorkerFunction> getAllWorkerFunctions() throws SQLException {
        List<WorkerFunction> functions = new ArrayList<>();
        String sql = "SELECT func_name FROM worker_functions";

        try (PreparedStatement stmt = conn.prepareStatement(sql);
             ResultSet rs = stmt.executeQuery()) {
            while (rs.next()) {
                functions.add(new WorkerFunction(
                        rs.getString("func_name")
                ));
            }
        }

        return functions;
    }

    public void update(Worker worker) throws SQLException {
        String sql = "UPDATE workers SET first_name = ?, name = ?, worker_func = ? WHERE email = ?";
        try (PreparedStatement stmt = conn.prepareStatement(sql)) {
            stmt.setString(1, worker.getFirstName());
            stmt.setString(2, worker.getLastName());
            stmt.setString(3, worker.getFuncName());
            stmt.setString(4, worker.getEmail());
            stmt.executeUpdate();
        }
    }

    public void deleteByEmail(String email) throws SQLException {
        String sql = "DELETE FROM workers WHERE email = ?";
        try (PreparedStatement stmt = conn.prepareStatement(sql)) {
            stmt.setString(1, email);
            stmt.executeUpdate();
        }
    }

    public boolean existsByEmail(String email) throws SQLException {
        String sql = "SELECT 1 FROM workers WHERE email = ? LIMIT 1";
        try (PreparedStatement stmt = conn.prepareStatement(sql)) {
            stmt.setString(1, email);
            try (ResultSet rs = stmt.executeQuery()) {
                return rs.next();
            }
        }
    }

}
