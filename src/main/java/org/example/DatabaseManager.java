package org.example;
import javax.swing.plaf.nimbus.State;
import java.sql.*;

/*
  Class managing database connection and creating its structure
 */
public class DatabaseManager {
    private static final String URL = "jdbc:postgresql://localhost:5432/dormitory_db";
    private static final String USER = "postgres";
    private static final String PASSWORD = "pap25";

    /*
     Establishing a connection with database
     */
    public static Connection getConnection() {
        Connection connection = null;
        try {
            Class.forName("org.postgresql.Driver");

            connection = DriverManager.getConnection(URL, USER, PASSWORD);
            System.out.println("Connected to database!");
        } catch (ClassNotFoundException e) {
            System.out.println("No driver found PostgreSQL JDBC: " + e.getMessage());
        } catch (SQLException e) {
            System.out.println("Error while connecting to database: " + e.getMessage());
        }
        return connection;
    }


    public static void createTables(Connection conn) {
        try (Statement stmt = conn.createStatement()) {
            // Table Account
            String createAccountsTable = "CREATE TABLE IF NOT EXISTS accounts (" +
                    "email VARCHAR(100) PRIMARY KEY," +
                    "password VARCHAR(100) NOT NULL," +
                    "user_type VARCHAR(50) NOT NULL" +
                    ")";
            stmt.execute(createAccountsTable);

            // Table Rooms
            String createRoomsTable = "CREATE TABLE IF NOT EXISTS rooms (" +
                    "room_id SERIAL PRIMARY KEY," +
                    "room_name VARCHAR(50) NOT NULL," +
                    "segment_name VARCHAR(100)," +
                    "floor_number INTEGER NOT NULL" +
                    ")";
            stmt.execute(createRoomsTable);


            // Table Residents
            String createResidentsTable = "CREATE TABLE IF NOT EXISTS residents (" +
                    "user_id SERIAL PRIMARY KEY," +
                    "email VARCHAR(100) UNIQUE NOT NULL," +
                    "first_name VARCHAR(50) NOT NULL," +
                    "name VARCHAR(50) NOT NULL," +
                    "room_id INTEGER," +
                    "FOREIGN KEY (email) REFERENCES accounts(email) ON UPDATE CASCADE," +
                    "FOREIGN KEY (room_id) REFERENCES rooms(room_id)" +
                    ")";
            stmt.execute(createResidentsTable);

            // Table Worker Functions
            String createWorkerFuncTable = "CREATE TABLE IF NOT EXISTS worker_functions (" +
                    "func_name VARCHAR(100) PRIMARY KEY" +
                    ")";
            stmt.execute(createWorkerFuncTable);

            // Table Admins
            String createAdminsTable = "CREATE TABLE IF NOT EXISTS admins (" +
                    "admin_id SERIAL PRIMARY KEY," +
                    "email VARCHAR(100) UNIQUE NOT NULL," +
                    "first_name VARCHAR(50) NOT NULL," +
                    "name VARCHAR(50) NOT NULL," +
                    "FOREIGN KEY (email) REFERENCES accounts(email) ON UPDATE CASCADE" +
                    ")";
            stmt.execute(createAdminsTable);

            // Table Workers
            String createWorkersTable = "CREATE TABLE IF NOT EXISTS workers (" +
                    "worker_id SERIAL PRIMARY KEY," +
                    "email VARCHAR(100) UNIQUE NOT NULL," +
                    "first_name VARCHAR(50) NOT NULL," +
                    "name VARCHAR(50) NOT NULL," +
                    "worker_func VARCHAR(100) NOT NULL," +
                    "FOREIGN KEY (email) REFERENCES accounts(email) ON UPDATE CASCADE," +
                    "FOREIGN KEY (worker_func) REFERENCES worker_functions(func_name)" +
                    ")";
            stmt.execute(createWorkersTable);

            // Table Defects
            String createDefectsTable = "CREATE TABLE IF NOT EXISTS defects (" +
                    "defect_name VARCHAR(100) PRIMARY KEY," +
                    "worker_func VARCHAR(100) NOT NULL," +
                    "FOREIGN KEY (worker_func) REFERENCES worker_functions(func_name)" +
                    ")";
            stmt.execute(createDefectsTable);

            // Table registrations
            String createRegistrationsTable = "CREATE TABLE IF NOT EXISTS registrations (" +
                    "registration_id SERIAL PRIMARY KEY," +
                    "user_id INTEGER NOT NULL," +
                    "defect_name VARCHAR(100) NOT NULL," +
                    "worker_id INTEGER," +
                    "date DATE NOT NULL," +
                    "room_id INTEGER NOT NULL," +
                    "image_url VARCHAR(100)," +
                    "description VARCHAR," +
                    "assigned BOOLEAN DEFAULT FALSE," +
                    "completed BOOLEAN DEFAULT FALSE," +
                    "FOREIGN KEY (user_id) REFERENCES residents(user_id)," +
                    "FOREIGN KEY (defect_name) REFERENCES defects(defect_name)," +
                    "FOREIGN KEY (worker_id) REFERENCES workers(worker_id)," +
                    "FOREIGN KEY (room_id) REFERENCES rooms(room_id)" +
                    ")";
            stmt.execute(createRegistrationsTable);

            // Table ResidentsInRooms
            String createResidentsInRoomsTable = "CREATE TABLE IF NOT EXISTS residents_in_rooms (" +
                    "id SERIAL PRIMARY KEY," +
                    "room_id INTEGER NOT NULL," +
                    "user_id INTEGER NOT NULL," +
                    "FOREIGN KEY (room_id) REFERENCES rooms(room_id)," +
                    "FOREIGN KEY (user_id) REFERENCES residents(user_id)," +
                    "UNIQUE (room_id, user_id)" +
                    ")";
            stmt.execute(createResidentsInRoomsTable);

            System.out.println("Tables created successfully!");

        } catch (SQLException e) {
            System.out.println("Error while creating tables: " + e.getMessage());
        }
    }

    public static boolean checkIfBaseEmpty(Connection conn) {
        String[] tablesToCheck = {"rooms", "accounts", "workers", "defects", "registrations", "residents_in_rooms"};
        try (Statement stmt = conn.createStatement()) {
            for (String table : tablesToCheck) {
                String sql = "SELECT COUNT(*) FROM " + table;
                try (ResultSet rs = stmt.executeQuery(sql)) {
                    if (rs.next() && rs.getInt(1) > 0){
                        return false;
                    }
                }
            }
        }
        catch (SQLException e) {
            System.out.println("Error while checking if tables empty: " + e.getMessage());
        }
        return true;
    }

    public static void clearTables(Connection conn) {
        String[] tables = {
                "registrations",
                "residents_in_rooms",
                "workers",
                "defects",
                "residents",
                "rooms",
                "accounts",
                "worker_functions",
        };
        try(Statement stmt = conn.createStatement()){
            stmt.execute("SET session_replication_role = 'replica';");

            for (String table : tables) {
                stmt.executeUpdate("TRUNCATE TABLE " + table + " RESTART IDENTITY CASCADE;"); // CASCADE - relations
            }

            stmt.execute("SET session_replication_role = 'origin';");

            System.out.println("Tables cleared successfully!");
        }
        catch (SQLException e) {
            System.out.println("Error while clearing tables: " + e.getMessage());
        }
    }

    /*
     Closing connection with database
     */
    public static void closeConnection(Connection connection) {
        if (connection != null) {
            try {
                connection.close();
                System.out.println("Connection ended");
            } catch (SQLException e) {
                System.out.println("Error while ending connection: " + e.getMessage());
            }
        }
    }


}