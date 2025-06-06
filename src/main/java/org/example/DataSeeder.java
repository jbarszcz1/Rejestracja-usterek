// src/main/java/org/example/DataSeeder.java
package org.example;

import org.example.DAO.AccountDAO;
import org.example.Models.*;

import java.sql.Connection;
import java.time.LocalDate;

/**
 * Populates each table with three sample records:
 * – accounts
 * – rooms
 * – residents + residents_in_rooms
 * – worker_functions
 * – workers
 * – defects
 * – registrations
 */
public class DataSeeder {

    /**
     * Inserts sample data into all tables in the correct order.
     * Any exception during the process is caught and logged.
     */
    public static void seed(Connection conn) {
        System.out.println("Starting data seeding...");
        try {
            // 1) Accounts (3 residents + 3 workers)
            AccountDAO accountDAO = new AccountDAO(conn);
            System.out.println(" • Inserting accounts");

            accountDAO.insert(new Account("a", "a", Account.UserType.ADMIN));

            // residents
            accountDAO.insert(new Account("r", "r", Account.UserType.RESIDENT));
            accountDAO.insert(new Account("maria.curie@pw.edu.pl", "polonirad", Account.UserType.RESIDENT));
            accountDAO.insert(new Account("robert.lewandowski@pw.edu.pl", "viscabarca9", Account.UserType.RESIDENT));
            accountDAO.insert(new Account("maryla.rodowicz@pw.edu.pl", "sylwesterz2", Account.UserType.RESIDENT));

            // workers
            accountDAO.insert(new Account("w", "w", Account.UserType.WORKER));
            accountDAO.insert(new Account("marek.zielony@kapiekapie.com", "marek1981", Account.UserType.WORKER));
            accountDAO.insert(new Account("anna.kowalska@zwarcie.com", "Burek123", Account.UserType.WORKER));
            accountDAO.insert(new Account("piotr.nowak@drzazga.com", "TajneHaslo55", Account.UserType.WORKER));
            // 2) Rooms
            System.out.println(" • Inserting rooms");
            Integer r101a   = new Room("101A",   "101", 1).insert(conn);
            Integer r213b   = new Room("213B",   "213", 2).insert(conn);
            Integer r350a   = new Room("350A",   "350", 3).insert(conn);
            Integer k2      = new Room("Kuchnia", null, 2).insert(conn);

            // 3) Residents + assignments
            System.out.println(" • Inserting residents & room assignments");
            Integer idTest = new Resident(
                    "r", "Test", "Testowy", r350a
            ).insert(conn);
            new ResidentInRoom(r101a, idTest).insert(conn);

            Integer idMaria = new Resident(
                    "maria.curie@pw.edu.pl", "Maria", "Curie", r101a
            ).insert(conn);
            new ResidentInRoom(r101a, idMaria).insert(conn);

            Integer idRobert = new Resident(
                    "robert.lewandowski@pw.edu.pl", "Robert", "Lewandowski", r213b
            ).insert(conn);
            new ResidentInRoom(r213b, idRobert).insert(conn);

            Integer idMaryla = new Resident(
                    "maryla.rodowicz@pw.edu.pl", "Maryla", "Rodowicz", r350a
            ).insert(conn);
            new ResidentInRoom(r350a, idMaryla).insert(conn);

            // 4) Worker functions
            System.out.println(" • Inserting worker functions");
            new WorkerFunction("Hydraulik").insert(conn);
            new WorkerFunction("Elektryk").insert(conn);
            new WorkerFunction("Stolarz").insert(conn);

            System.out.println(" • Inserting workers");
            Integer w1 = new Worker("marek.zielony@kapiekapie.com", "Marek", "Zielony", "Hydraulik").insert(conn);
            Integer w2 = new Worker("anna.kowalska@zwarcie.com", "Anna", "Kowalska", "Elektryk").insert(conn);
            Integer w3 = new Worker("piotr.nowak@drzazga.com", "Piotr", "Nowak", "Stolarz").insert(conn);
            Integer w0 = new Worker("w", "Worker", "Testowy", "Stolarz").insert(conn);

            // 6) Defects
            System.out.println(" • Inserting defect types");
            new Defect("Wadliwy kran",     "Hydraulik").insert(conn);
            new Defect("Wadliwe gniazdko", "Elektryk").insert(conn);
            new Defect("Zepsute drzwi",    "Stolarz").insert(conn);

            // 7) Registrations
            System.out.println(" • Inserting registrations");
            new Registration(
                    idMaria, "Wadliwy kran",     null,
                    LocalDate.now(), r101a,
                    "/images/faucet.jpg",         "Kapiaca woda z kranu."
            ).insert(conn);

            new Registration(
                    idRobert, "Wadliwe gniazdko",   null,
                    LocalDate.now(), r213b,
                    "/images/98737.jpg",          "W moim pokoju nie dziala gniazdko."
            ).insert(conn);

            new Registration(
                    idMaryla, "Zepsute drzwi",    w0,
                    LocalDate.now(), k2,
                    "/images/24209.jpg",          "Zepsuly się drzwi do kuchni."
            ).insert(conn);

            new Registration(
                    idMaryla, "Zepsute krzeslo",    w0,
                    LocalDate.now(), k2,
                    "/images/24206.jpg",          "Zepsulo sie krzeslo kuchni."
            ).insert(conn);

            new Registration(
                    idMaryla, "Zepsuty stol",    w0,
                    LocalDate.now(), k2,
                    "/images/24222.jpg",          "Oberwana noga od stolu."
            ).insert(conn);

            System.out.println("Data seeding completed successfully");
        } catch (Exception e) {
            System.err.println("Error during data seeding: " + e.getMessage());
            e.printStackTrace();
        }
    }
}
