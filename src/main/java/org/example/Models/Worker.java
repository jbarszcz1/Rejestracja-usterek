package org.example.Models;

import org.example.DAO.WorkerDAO;

import java.sql.Connection;

public class Worker {
    private final String email;
    private final String firstName;
    private final String lastName;
    private final String funcName;

    public Worker(String email, String firstName, String lastName, String funcName) {
        this.email = email;
        this.firstName = firstName;
        this.lastName = lastName;
        this.funcName = funcName;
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

    public String getFuncName() {
        return funcName;
    }

    /**
     * Deleguje dodanie pracownika do DAO
     * @return worker_id lub null w przypadku błędu
     */
    public Integer insert(Connection conn) {
        try {
            WorkerDAO dao = new WorkerDAO(conn);
            return dao.insert(this);
        } catch (Exception e) {
            System.err.println("Worker.insert error: " + e.getMessage());
            return null;
        }
    }
    public static int fetchIdByEmail(Connection conn, String email) {
        try {
            WorkerDAO dao = new WorkerDAO(conn);
            return dao.fetchIdByEmail(email);
        } catch (Exception e) {
            System.err.println("Worker.fetchIdByEmail error: " + e.getMessage());
            return -1;
        }
    }

}
