package org.example.DAO;

import org.example.Models.WorkerFunction;

import java.sql.*;
import java.util.ArrayList;
import java.util.List;

public class WorkerFunctionDAO {
    private final Connection connection;

    public WorkerFunctionDAO(Connection connection) {
        this.connection = connection;
    }

    public void insert(WorkerFunction function) throws SQLException {
        String sql = "INSERT INTO worker_functions(func_name) VALUES(?)";
        try (PreparedStatement stmt = connection.prepareStatement(sql)) {
            stmt.setString(1, function.funcName());
            stmt.executeUpdate();
        }
    }

    public void update(String oldFuncName, WorkerFunction updatedFunction) throws SQLException {
        String sql = "UPDATE worker_functions SET func_name = ? WHERE func_name = ?";
        try (PreparedStatement stmt = connection.prepareStatement(sql)) {
            stmt.setString(1, updatedFunction.funcName());
            stmt.setString(2, oldFuncName);
            stmt.executeUpdate();
        }
    }

    public void deleteByName(String funcName) throws SQLException {
        String sql = "DELETE FROM worker_functions WHERE func_name = ?";
        try (PreparedStatement stmt = connection.prepareStatement(sql)) {
            stmt.setString(1, funcName);
            stmt.executeUpdate();
        }
    }

    public List<WorkerFunction> getAllFunctions() throws SQLException {
        List<WorkerFunction> functions = new ArrayList<>();
        String sql = "SELECT func_name FROM worker_functions";

        try (PreparedStatement stmt = connection.prepareStatement(sql);
             ResultSet rs = stmt.executeQuery()) {
            while (rs.next()) {
                functions.add(new WorkerFunction(rs.getString("func_name")));
            }
        }

        return functions;
    }
}
