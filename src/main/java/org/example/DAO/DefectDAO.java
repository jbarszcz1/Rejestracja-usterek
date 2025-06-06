package org.example.DAO;

import org.example.Models.Defect;

import java.sql.*;
import java.util.*;

public class DefectDAO {
    private final Connection connection;

    public DefectDAO(Connection connection) {
        this.connection = connection;
    }

    public List<Defect> getAllDefects() throws SQLException {
        List<Defect> defects = new ArrayList<>();
        String sql = "SELECT defect_name, worker_func FROM defects";

        try (PreparedStatement stmt = connection.prepareStatement(sql);
             ResultSet rs = stmt.executeQuery()) {
            while (rs.next()) {
                String name = rs.getString("defect_name");
                String func = rs.getString("worker_func");
                defects.add(new Defect(name, func));
            }
        }
        return defects;
    }

    public void insert(Defect defect) throws SQLException {
        String sql = "INSERT INTO defects (defect_name, worker_func) VALUES (?, ?)";
        try (PreparedStatement stmt = connection.prepareStatement(sql)) {
            stmt.setString(1, defect.defectName());
            stmt.setString(2, defect.funcName());
            stmt.executeUpdate();
        }
    }

    public void deleteByName(String defectName) throws SQLException {
        String sql = "DELETE FROM defects WHERE defect_name = ?";
        try (PreparedStatement stmt = connection.prepareStatement(sql)) {
            stmt.setString(1, defectName);
            stmt.executeUpdate();
        }
    }
}
