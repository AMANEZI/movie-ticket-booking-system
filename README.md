# Movie Ticket Booking System (Core Java)

A simple **Movie Ticket Booking System** built using **Core Java** and **JDBC + MySQL** (with automatic table creation and one-time CSV import via `FileManager`), supporting both a **menu-driven CLI** and a **Swing GUI**.

---

## Features

1. **View Movies & Showtimes** – Lists all available movies, genres, durations, showtimes, and available seat counts.
2. **Book Tickets** – Choose a movie and showtime, view the seat layout (CLI: `[A1]` vs `[XX]`; GUI: 20-seat green/blue/red grid), select seats, choose Regular (Rs. 150) or Premium (Rs. 250) tickets, apply an optional coupon (`SAVE10` or `MOVIE20`), and complete simulated payment.
3. **Cancel Booking** – Cancel any confirmed booking by Booking ID and automatically release those seats.
4. **View My Bookings** – View all confirmed and cancelled bookings for your email.
5. **Admin: Add / Remove Movie** – Add new movies with custom showtimes or remove existing movies (via CLI Admin Menu or GUI Admin Tab).
6. **Persistent Storage (JDBC + MySQL)** – Stores movies, showtimes, booked seats, and bookings in MySQL (`movie_booking` database) so data stays after restart, with a one-time automatic import from old `data/*.csv` files if the database tables are empty.
7. **Dual Interface (CLI + Swing GUI)** – Both `main.MovieBookingApp` and `gui.MovieBookingGUI` reuse the same `model`, `service`, and `util` classes.

---

## Folder Structure

```text
JAVA PROJECT/
├── data/                         # Optional legacy CSV files (imported once if DB tables are empty)
│   ├── movies.csv
│   └── bookings.csv
├── lib/
│   └── mysql-connector-j-26.10.0.jar
├── out/
├── README.md
└── src/
    ├── model/
    │   ├── Seat.java
    │   ├── Ticket.java
    │   ├── RegularTicket.java
    │   ├── PremiumTicket.java
    │   ├── Show.java
    │   ├── Movie.java
    │   ├── User.java
    │   └── Booking.java
    ├── service/
    │   ├── MovieService.java
    │   └── BookingService.java
    ├── util/
    │   ├── InvalidInputException.java
    │   ├── SeatAlreadyBookedException.java
    │   ├── InputValidator.java
    │   ├── PaymentProcessor.java
    │   ├── FileManager.java
    │   └── DatabaseManager.java
    ├── gui/
    │   └── MovieBookingGUI.java
    └── main/
        └── MovieBookingApp.java
```

---

## Core Java Concepts Used

| Concept | Where It Is Used (Files & Classes) |
| :--- | :--- |
| **Packages** | Organized into `model`, `service`, `util`, `main`, and `gui` packages. |
| **OOP & Encapsulation** | `Seat` (`src/model/Seat.java`), `Ticket` (`src/model/Ticket.java`), `Show` (`src/model/Show.java`), `Movie` (`src/model/Movie.java`), `User` (`src/model/User.java`), and `Booking` (`src/model/Booking.java`) use `private` fields with getters/setters. |
| **Inheritance & Abstraction** | Abstract `Ticket` (`src/model/Ticket.java`) extended by `RegularTicket` (`src/model/RegularTicket.java`) and `PremiumTicket` (`src/model/PremiumTicket.java`) with different `calculatePrice()` implementations. |
| **Method Overloading** | `BookingService` (`src/service/BookingService.java`) provides `bookTicket(user, movie, show, seatNumbers, ticketType)` and `bookTicket(user, movie, show, seatNumbers, ticketType, couponCode)`. |
| **Exception Handling** | Custom exceptions `InvalidInputException` (`src/util/InvalidInputException.java`) and `SeatAlreadyBookedException` (`src/util/SeatAlreadyBookedException.java`), plus `try/catch/finally`, `try-with-resources`, and friendly `SQLException` handling in `DatabaseManager`, `MovieBookingApp`, `MovieBookingGUI`, `FileManager`, and `PaymentProcessor`. |
| **Multithreading** | `PaymentProcessor` (`src/util/PaymentProcessor.java`) runs payment simulation on a separate `Thread`; `Show.bookSeats()` and `Show.releaseSeats()` (`src/model/Show.java`) use `synchronized` to prevent double booking; `MovieBookingGUI` (`src/gui/MovieBookingGUI.java`) uses `SwingWorker` so the UI stays responsive. |
| **JDBC & MySQL** | `DatabaseManager` (`src/util/DatabaseManager.java`) uses `DriverManager`, `Connection`, `PreparedStatement`, `ResultSet`, and transactions to persist `movies`, `shows`, and `bookings` in MySQL (`lib/mysql-connector-j-26.10.0.jar`). |
| **File Handling** | `FileManager` (`src/util/FileManager.java`) uses `BufferedReader`/`FileReader` and `BufferedWriter`/`FileWriter` for CSV files and powers the one-time CSV-to-MySQL import when tables are empty. |

---

## MySQL Setup & SQL Schema

1. Make sure MySQL Server is running on `localhost:3306`.
2. Create the database in MySQL:
   ```sql
   CREATE DATABASE IF NOT EXISTS movie_booking;
   ```
3. Open `src/util/DatabaseManager.java` and update `USER` and `PASSWORD` constants if needed (`URL = "jdbc:mysql://localhost:3306/movie_booking?useSSL=false&allowPublicKeyRetrieval=true"`, `USER = "root"`, `PASSWORD = "YOUR_PASSWORD"`).
4. On startup, `DatabaseManager.initializeDatabase()` automatically creates the following tables (with primary keys and foreign keys):

```sql
CREATE TABLE IF NOT EXISTS movies (
    movie_id VARCHAR(20) PRIMARY KEY,
    title VARCHAR(100) NOT NULL,
    genre VARCHAR(50) NOT NULL,
    duration_minutes INT NOT NULL
);

CREATE TABLE IF NOT EXISTS shows (
    movie_id VARCHAR(20) NOT NULL,
    show_id VARCHAR(20) NOT NULL,
    show_time VARCHAR(50) NOT NULL,
    booked_seats VARCHAR(255) NOT NULL DEFAULT '',
    PRIMARY KEY (movie_id, show_id),
    FOREIGN KEY (movie_id) REFERENCES movies(movie_id) ON DELETE CASCADE
);

CREATE TABLE IF NOT EXISTS bookings (
    booking_id VARCHAR(20) PRIMARY KEY,
    user_id VARCHAR(20) NOT NULL,
    user_name VARCHAR(100) NOT NULL,
    user_email VARCHAR(100) NOT NULL,
    movie_id VARCHAR(20),
    movie_title VARCHAR(100) NOT NULL,
    show_id VARCHAR(20),
    show_time VARCHAR(50) NOT NULL,
    ticket_type VARCHAR(20) NOT NULL,
    seats VARCHAR(255) NOT NULL,
    total_amount DOUBLE NOT NULL,
    coupon_code VARCHAR(30) NOT NULL,
    status VARCHAR(20) NOT NULL,
    FOREIGN KEY (movie_id, show_id) REFERENCES shows(movie_id, show_id) ON DELETE SET NULL
);
```

---

## How to Compile and Run

Open PowerShell in the project root (`JAVA PROJECT`):

1. **Compile (both GUI and CLI):**
   ```powershell
   New-Item -ItemType Directory -Force -Path out | Out-Null
   javac -d out -cp "lib\*" src\util\*.java src\model\*.java src\service\*.java src\main\*.java src\gui\*.java
   ```

2. **Run the Swing GUI:**
   ```powershell
   java -cp "out;lib\*" gui.MovieBookingGUI
   ```

3. **Run the CLI version:**
   ```powershell
   java -cp "out;lib\*" main.MovieBookingApp
   ```

> **Note:** On the first run with empty tables, if `data/movies.csv` / `data/bookings.csv` exist, `DatabaseManager` imports them once into MySQL; otherwise it inserts 3 sample movies (`Interstellar`, `Inception`, `3 Idiots`).

---

## Sample Menu Output

```text
=================================================
     WELCOME TO MOVIE TICKET BOOKING SYSTEM      
=================================================
Enter your name: Alice
Enter your email: alice@example.com
Welcome, Alice!

================ MAIN MENU ================
1. View movies and showtimes
2. Book tickets
3. Cancel booking
4. View my bookings
5. Admin: add / remove movie
6. Exit
===========================================
Choose an option (1-6): 2

================ NOW SHOWING ================
M1 | Interstellar | Genre: Sci-Fi | Duration: 169 mins
     -> S1 : 10:00 AM (Available seats: 20/20)
     -> S2 : 02:30 PM (Available seats: 20/20)
     -> S3 : 07:00 PM (Available seats: 20/20)
M2 | Inception | Genre: Action/Sci-Fi | Duration: 148 mins
     -> S1 : 11:15 AM (Available seats: 20/20)
     -> S2 : 04:00 PM (Available seats: 20/20)
M3 | 3 Idiots | Genre: Comedy/Drama | Duration: 170 mins
     -> S1 : 01:00 PM (Available seats: 20/20)
     -> S2 : 06:30 PM (Available seats: 20/20)
=============================================
Enter Movie ID (e.g., M1): M1
Enter Show ID (e.g., S1): S1

========= SEAT LAYOUT (10:00 AM) =========
              [  SCREEN THIS WAY  ]

Row A :  [A1]  [A2]  [A3]  [A4]  [A5]  
Row B :  [B1]  [B2]  [B3]  [B4]  [B5]  
Row C :  [C1]  [C2]  [C3]  [C4]  [C5]  
Row D :  [D1]  [D2]  [D3]  [D4]  [D5]  

Legend: [A1] = Available   [XX] = Booked
================================================
Enter seat numbers separated by comma (e.g., A1, A2): A1, A2
Select Ticket Type:
1. Regular (Rs. 150 per seat)
2. Premium (Rs. 250 per seat)
Enter choice (1 or 2): 1
Enter coupon code (SAVE10 / MOVIE20) or press Enter to skip:

[Payment Thread] Initiating payment of Rs. 300.00...
[Payment Thread] Connecting to payment gateway...
[Payment Thread] Verifying transaction...
[Payment Thread] Payment approved!
[Payment Thread] Payment process finished.

Booking Confirmed!
--------------------------------------------------
Booking ID  : B101 [CONFIRMED]
Movie       : Interstellar (M1)
Showtime    : 10:00 AM (S1)
Seats       : A1, A2 (REGULAR)
Coupon      : NONE
Total Paid  : Rs. 300.00
--------------------------------------------------
```
## To run in terminal 
javac -cp "lib/*" -d out (Get-ChildItem -Recurse src -Filter *.java).FullName; java -cp "out;lib/*" gui.MovieBookingGUI
