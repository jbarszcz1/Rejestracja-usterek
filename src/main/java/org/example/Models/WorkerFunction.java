package org.example.Models;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.SQLException;

public class WorkerFunction {
    private final String funcName;

    public WorkerFunction(String funcName) {
        this.funcName = funcName;
    }

    public String funcName() {
        return funcName;
    }

    /** Adding worker functions. */
    public boolean insert(Connection conn) {
        String sql = "INSERT INTO worker_functions(func_name) VALUES(?)";
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, funcName);
            return ps.executeUpdate() == 1;
        } catch (SQLException e) {
            System.err.println("WorkerFunction.insert error: " + e.getMessage());
            return false;
        }
    }
}
