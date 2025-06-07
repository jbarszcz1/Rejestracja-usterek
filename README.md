# PAP2025L-Z05


***


## An app to register defects in dormitory.


## Description
The aim of this project is to create an application for registering, managing, and tracking defects in a dormitory. The system allows for efficient communication between residents, administrators, and technical workers to streamline the process of reporting and resolving issues.

### User Roles
There are three types of user accounts, each with specific access and functionality:

- Resident – can report defects and check their repair status

- Administrator – oversees all reports, assigns tasks, manages users

- Technical Worker – views assigned defects, updates repair status 

### Login & Navigation
  After starting the application, users log in through the login window. Based on their role, they are redirected to the appropriate interface:
 - Resident → Resident Panel
 - Administrator → Admin Panel
 - Technical Worker → Technician Panel

## Technologies Used
- Java – main programming language

- Swing – user interface framework

- SQL – for database communication

- PostgreSQL – relational database system


## Visuals
### Login Window
![Login Window](screenshots/logowanie.png)

### Resident Panel
![Resident Panel](screenshots/panel_mieszkanca.png)

### Admin Panel
![Admin Panel](screenshots/panel_admin.png)

### Technician Panel
![Technician Panel](screenshots/okno_pracownika.png)


### Report Defect Form
![Report Defect Form](screenshots/dodanie_usterki.png)

### Details About Reported Defect
![Details About Reported Defect](screenshots/szczegoly_usterki.png)

## Installation
### 🚀 How to Run

To run the application:

1. Make sure you have **Java (JDK 17 or higher)** and **PostgreSQL** installed and configured.
2. Clone this repository:

   ```bash
   git clone https://gitlab-stud.elka.pw.edu.pl/pkozlow1/pap2025l-z05.git
   cd pap2025l-z05
   ```

3. Open the project in your preferred Java IDE
4. Set up the database (see below)
### Database Setup 
1. Open a terminal.

2. Run the following commands:

   ```bash
      CREATE DATABASE dormitory_db;
   ```

3. Make sure the PostgreSQL user is set as follows in your environment or app config:

   - Username: postgres

   - Password: pap25

   - Database name: dormitory_db

## Usage


1. Launch the application and log in with one of the available user accounts:
   - **Resident** – report defects
   - **Administrator** – manage defect reports and users
   - **Technical Worker** – view and update assigned defect reports

2. Resident:
   - Navigate to the defect reporting panel
   - Fill in the defect report form
   - View the status of previously submitted reports

3. Administrator:
   - View all submitted defect reports
   - Assign reports to technical workers
   - Manage user accounts

4. Technical Worker:
   - View assigned defect reports
   - Update the status of repairs (e.g., In Progress, Completed)

5. After completing their tasks, users can close the application.

## Roadmap
- Deploy the database on an external server to allow remote access.
## Authors
 - Piotr Kozłowski
 - Julia Kiełbik
 - Jakub Barszczewski
 - Klaudia Niedziałkowska

