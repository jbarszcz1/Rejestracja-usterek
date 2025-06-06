package org.example.Models;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.SQLException;

public class Defect {
    private final String defectName;
    private final String funcName;

    public Defect(String defectName, String funcName) {
        this.defectName = defectName;
        this.funcName = funcName;
    }

    public String defectName() {
        return defectName;
    }

    public String funcName() {
        return funcName;
    }

    /** Adding defect to defects. */
    public boolean insert(Connection conn) {
        String sql = "INSERT INTO defects(defect_name, worker_func) VALUES(?, ?)";
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, defectName);
            ps.setString(2, funcName);
            return ps.executeUpdate() == 1;
        } catch (SQLException e) {
            System.err.println("Defect.insert error: " + e.getMessage());
            return false;
        }
    }
}
