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
Depending on what you are making, it can be a good idea to include screenshots or even a video (you'll frequently see GIFs rather than actual videos). Tools like ttygif can help, but check out Asciinema for a more sophisticated method.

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
Use examples liberally, and show the expected output if you can. It's helpful to have inline the smallest example of usage that you can demonstrate, while providing links to more sophisticated examples if they are too long to reasonably include in the README.

## Roadmap
If you have ideas for releases in the future, it is a good idea to list them in the README.


## Authors
 - Piotr Kozłowski
 - Julia Kiełbik
 - Jakub Barszczewski
 - Klaudia Niedziałkowska

