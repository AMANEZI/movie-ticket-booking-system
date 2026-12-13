package util;

import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import model.Booking;
import model.Movie;
import model.PremiumTicket;
import model.RegularTicket;
import model.Seat;
import model.Show;
import model.Ticket;
import model.User;

// JDBC + MySQL: Handles database connection, table creation, CSV import, and CRUD operations
public class DatabaseManager {
    private static final String URL = "jdbc:mysql://localhost:3306/movie_booking?useSSL=false&allowPublicKeyRetrieval=true";
    private static final String USER = "root";
    private static final String PASSWORD = "YOUR_PASSWORD";

    private static boolean initialized = false;

    public static Connection getConnection() throws SQLException {
        return DriverManager.getConnection(URL, USER, PASSWORD);
    }

    // Translates technical SQLExceptions into clear, beginner-friendly messages
    public static String getFriendlyErrorMessage(SQLException e) {
        int errorCode = e.getErrorCode();
        String sqlState = e.getSQLState() != null ? e.getSQLState() : "";
        String msg = e.getMessage() != null ? e.getMessage() : "";

        if (errorCode == 1045 || "28000".equals(sqlState)) {
            return "MySQL login failed (Access Denied for user '" + USER + "'). "
                    + "Please update PASSWORD in src/util/DatabaseManager.java.";
        }
        if (errorCode == 1049 || msg.toLowerCase().contains("unknown database")) {
            return "Database 'movie_booking' was not found. "
                    + "Please run: CREATE DATABASE movie_booking;";
        }
        if (sqlState.startsWith("08") || msg.toLowerCase().contains("communications link failure")) {
            return "Cannot connect to MySQL at localhost:3306. "
                    + "Please make sure the MySQL server is running.";
        }
        return "Database error: " + msg;
    }

    public static synchronized void initializeDatabase() {
        if (initialized) {
            return;
        }

        String createMoviesSql = "CREATE TABLE IF NOT EXISTS movies ("
                + "movie_id VARCHAR(20) PRIMARY KEY, "
                + "title VARCHAR(100) NOT NULL, "
                + "genre VARCHAR(50) NOT NULL, "
                + "duration_minutes INT NOT NULL"
                + ")";

        String createShowsSql = "CREATE TABLE IF NOT EXISTS shows ("
                + "movie_id VARCHAR(20) NOT NULL, "
                + "show_id VARCHAR(20) NOT NULL, "
                + "show_time VARCHAR(50) NOT NULL, "
                + "booked_seats VARCHAR(255) NOT NULL DEFAULT '', "
                + "PRIMARY KEY (movie_id, show_id), "
                + "FOREIGN KEY (movie_id) REFERENCES movies(movie_id) ON DELETE CASCADE"
                + ")";

        String createBookingsSql = "CREATE TABLE IF NOT EXISTS bookings ("
                + "booking_id VARCHAR(20) PRIMARY KEY, "
                + "user_id VARCHAR(20) NOT NULL, "
                + "user_name VARCHAR(100) NOT NULL, "
                + "user_email VARCHAR(100) NOT NULL, "
                + "movie_id VARCHAR(20), "
                + "movie_title VARCHAR(100) NOT NULL, "
                + "show_id VARCHAR(20), "
                + "show_time VARCHAR(50) NOT NULL, "
                + "ticket_type VARCHAR(20) NOT NULL, "
                + "seats VARCHAR(255) NOT NULL, "
                + "total_amount DOUBLE NOT NULL, "
                + "coupon_code VARCHAR(30) NOT NULL, "
                + "status VARCHAR(20) NOT NULL, "
                + "FOREIGN KEY (movie_id, show_id) REFERENCES shows(movie_id, show_id) ON DELETE SET NULL"
                + ")";

        try (Connection conn = getConnection();
                PreparedStatement psMovies = conn.prepareStatement(createMoviesSql);
                PreparedStatement psShows = conn.prepareStatement(createShowsSql);
                PreparedStatement psBookings = conn.prepareStatement(createBookingsSql)) {

            psMovies.executeUpdate();
            psShows.executeUpdate();
            psBookings.executeUpdate();

            seedMoviesIfEmpty(conn);
            importBookingsFromCsvIfEmpty(conn);

            initialized = true;
        } catch (SQLException e) {
            throw new IllegalStateException(getFriendlyErrorMessage(e), e);
        }
    }

    private static void seedMoviesIfEmpty(Connection conn) throws SQLException {
        if (!isTableEmpty(conn, "movies")) {
            return;
        }

        List<Movie> initialMovies;
        if (FileManager.hasMoviesCsv()) {
            initialMovies = FileManager.loadMovies();
            if (initialMovies.isEmpty()) {
                initialMovies = createDefaultMovies();
            } else {
                System.out.println("[DB] Imported movies from data/movies.csv into MySQL.");
            }
        } else {
            initialMovies = createDefaultMovies();
        }

        for (Movie movie : initialMovies) {
            insertMovieAndShows(conn, movie);
        }
    }

    private static void importBookingsFromCsvIfEmpty(Connection conn) throws SQLException {
        if (!isTableEmpty(conn, "bookings") || !FileManager.hasBookingsCsv()) {
            return;
        }

        List<Booking> csvBookings = FileManager.loadBookings();
        if (csvBookings.isEmpty()) {
            return;
        }

        for (Booking booking : csvBookings) {
            boolean showExists = doesShowExist(conn, booking.getMovieId(), booking.getShowId());
            String insertSql = "INSERT INTO bookings (booking_id, user_id, user_name, user_email, "
                    + "movie_id, movie_title, show_id, show_time, ticket_type, seats, "
                    + "total_amount, coupon_code, status) "
                    + "VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?)";

            try (PreparedStatement ps = conn.prepareStatement(insertSql)) {
                ps.setString(1, booking.getBookingId());
                ps.setString(2, booking.getUser().getUserId());
                ps.setString(3, booking.getUser().getName());
                ps.setString(4, booking.getUser().getEmail());
                if (showExists) {
                    ps.setString(5, booking.getMovieId());
                    ps.setString(7, booking.getShowId());
                } else {
                    ps.setNull(5, java.sql.Types.VARCHAR);
                    ps.setNull(7, java.sql.Types.VARCHAR);
                }
                ps.setString(6, booking.getMovieTitle());
                ps.setString(8, booking.getShowTime());
                String ticketType = booking.getTickets().isEmpty()
                        ? "REGULAR"
                        : booking.getTickets().get(0).getTicketType();
                ps.setString(9, ticketType);
                ps.setString(10, String.join(",", booking.getSeatNumbers()));
                ps.setDouble(11, booking.getTotalAmount());
                ps.setString(12, booking.getCouponCode());
                ps.setString(13, booking.getStatus());
                ps.executeUpdate();
            }

            if (showExists && "CONFIRMED".equalsIgnoreCase(booking.getStatus())) {
                mergeBookedSeatsInShow(conn, booking.getMovieId(), booking.getShowId(), booking.getSeatNumbers());
            }
        }
        System.out.println("[DB] Imported bookings from data/bookings.csv into MySQL.");
    }

    private static boolean isTableEmpty(Connection conn, String tableName) throws SQLException {
        String sql = "SELECT COUNT(*) FROM " + tableName;
        try (PreparedStatement ps = conn.prepareStatement(sql);
                ResultSet rs = ps.executeQuery()) {
            return rs.next() && rs.getInt(1) == 0;
        }
    }

    private static boolean doesShowExist(Connection conn, String movieId, String showId) throws SQLException {
        String sql = "SELECT 1 FROM shows WHERE movie_id = ? AND show_id = ?";
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, movieId);
            ps.setString(2, showId);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next();
            }
        }
    }

    private static void mergeBookedSeatsInShow(Connection conn, String movieId, String showId, List<String> newSeats)
            throws SQLException {
        String selectSql = "SELECT booked_seats FROM shows WHERE movie_id = ? AND show_id = ?";
        String existing = "";
        try (PreparedStatement ps = conn.prepareStatement(selectSql)) {
            ps.setString(1, movieId);
            ps.setString(2, showId);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    existing = rs.getString("booked_seats");
                }
            }
        }

        List<String> merged = parseBookedSeatsString(existing);
        for (String seat : newSeats) {
            if (!merged.contains(seat)) {
                merged.add(seat);
            }
        }
        updateShowBookedSeats(conn, movieId, showId, String.join(",", merged));
    }

    public static List<Movie> loadMovies() {
        initializeDatabase();
        Map<String, Movie> movieMap = new LinkedHashMap<>();

        String movieSql = "SELECT movie_id, title, genre, duration_minutes FROM movies "
                + "ORDER BY CAST(SUBSTRING(movie_id, 2) AS UNSIGNED), movie_id";
        String showSql = "SELECT movie_id, show_id, show_time, booked_seats FROM shows "
                + "ORDER BY movie_id, CAST(SUBSTRING(show_id, 2) AS UNSIGNED), show_id";

        try (Connection conn = getConnection();
                PreparedStatement psMovies = conn.prepareStatement(movieSql);
                ResultSet rsMovies = psMovies.executeQuery()) {

            while (rsMovies.next()) {
                Movie movie = new Movie(
                        rsMovies.getString("movie_id"),
                        rsMovies.getString("title"),
                        rsMovies.getString("genre"),
                        rsMovies.getInt("duration_minutes"));
                movieMap.put(movie.getMovieId(), movie);
            }

            try (PreparedStatement psShows = conn.prepareStatement(showSql);
                    ResultSet rsShows = psShows.executeQuery()) {
                while (rsShows.next()) {
                    Movie movie = movieMap.get(rsShows.getString("movie_id"));
                    if (movie == null) {
                        continue;
                    }
                    Show show = new Show(rsShows.getString("show_id"), rsShows.getString("show_time"));
                    List<String> bookedSeats = parseBookedSeatsString(rsShows.getString("booked_seats"));
                    for (String seatNum : bookedSeats) {
                        Seat seat = show.findSeat(seatNum);
                        if (seat != null) {
                            seat.setBooked(true);
                        }
                    }
                    movie.addShow(show);
                }
            }
        } catch (SQLException e) {
            throw new IllegalStateException(getFriendlyErrorMessage(e), e);
        }

        return new ArrayList<>(movieMap.values());
    }

    public static void addMovie(Movie movie) {
        initializeDatabase();
        try (Connection conn = getConnection()) {
            conn.setAutoCommit(false);
            try {
                insertMovieAndShows(conn, movie);
                conn.commit();
            } catch (SQLException e) {
                conn.rollback();
                throw e;
            }
        } catch (SQLException e) {
            throw new IllegalStateException(getFriendlyErrorMessage(e), e);
        }
    }

    private static void insertMovieAndShows(Connection conn, Movie movie) throws SQLException {
        String insertMovieSql = "INSERT INTO movies (movie_id, title, genre, duration_minutes) VALUES (?, ?, ?, ?)";
        try (PreparedStatement ps = conn.prepareStatement(insertMovieSql)) {
            ps.setString(1, movie.getMovieId());
            ps.setString(2, movie.getTitle());
            ps.setString(3, movie.getGenre());
            ps.setInt(4, movie.getDurationMinutes());
            ps.executeUpdate();
        }

        String insertShowSql = "INSERT INTO shows (movie_id, show_id, show_time, booked_seats) VALUES (?, ?, ?, ?)";
        try (PreparedStatement ps = conn.prepareStatement(insertShowSql)) {
            for (Show show : movie.getShows()) {
                ps.setString(1, movie.getMovieId());
                ps.setString(2, show.getShowId());
                ps.setString(3, show.getShowTime());
                ps.setString(4, extractBookedSeatsString(show));
                ps.executeUpdate();
            }
        }
    }

    public static void removeMovie(String movieId) {
        initializeDatabase();
        String detachBookingsSql = "UPDATE bookings SET movie_id = NULL, show_id = NULL WHERE movie_id = ?";
        String deleteMovieSql = "DELETE FROM movies WHERE movie_id = ?";

        try (Connection conn = getConnection()) {
            conn.setAutoCommit(false);
            try (PreparedStatement psDetach = conn.prepareStatement(detachBookingsSql);
                    PreparedStatement psDelete = conn.prepareStatement(deleteMovieSql)) {
                psDetach.setString(1, movieId);
                psDetach.executeUpdate();

                psDelete.setString(1, movieId);
                psDelete.executeUpdate();

                conn.commit();
            } catch (SQLException e) {
                conn.rollback();
                throw e;
            }
        } catch (SQLException e) {
            throw new IllegalStateException(getFriendlyErrorMessage(e), e);
        }
    }

    public static List<Booking> loadBookings() {
        initializeDatabase();
        List<Booking> bookings = new ArrayList<>();
        String sql = "SELECT booking_id, user_id, user_name, user_email, movie_id, movie_title, "
                + "show_id, show_time, ticket_type, seats, total_amount, coupon_code, status "
                + "FROM bookings ORDER BY CAST(SUBSTRING(booking_id, 2) AS UNSIGNED), booking_id";

        try (Connection conn = getConnection();
                PreparedStatement ps = conn.prepareStatement(sql);
                ResultSet rs = ps.executeQuery()) {

            while (rs.next()) {
                String bookingId = rs.getString("booking_id");
                User user = new User(
                        rs.getString("user_id"),
                        rs.getString("user_name"),
                        rs.getString("user_email"));
                String movieId = rs.getString("movie_id");
                if (movieId == null) {
                    movieId = "DELETED";
                }
                String movieTitle = rs.getString("movie_title");
                String showId = rs.getString("show_id");
                if (showId == null) {
                    showId = "DELETED";
                }
                String showTime = rs.getString("show_time");
                String ticketType = rs.getString("ticket_type");
                List<String> seatList = parseBookedSeatsString(rs.getString("seats"));
                double totalAmount = rs.getDouble("total_amount");
                String couponCode = rs.getString("coupon_code");
                String status = rs.getString("status");

                List<Ticket> tickets = new ArrayList<>();
                for (String seatNum : seatList) {
                    if ("PREMIUM".equalsIgnoreCase(ticketType)) {
                        tickets.add(new PremiumTicket(seatNum));
                    } else {
                        tickets.add(new RegularTicket(seatNum));
                    }
                }

                bookings.add(new Booking(bookingId, user, movieId, movieTitle,
                        showId, showTime, tickets, totalAmount, couponCode, status));
            }
        } catch (SQLException e) {
            throw new IllegalStateException(getFriendlyErrorMessage(e), e);
        }
        return bookings;
    }

    public static void saveBookingAndUpdateShow(Booking booking, Show show) {
        initializeDatabase();
        String insertBookingSql = "INSERT INTO bookings (booking_id, user_id, user_name, user_email, "
                + "movie_id, movie_title, show_id, show_time, ticket_type, seats, "
                + "total_amount, coupon_code, status) "
                + "VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?)";

        try (Connection conn = getConnection()) {
            conn.setAutoCommit(false);
            try (PreparedStatement ps = conn.prepareStatement(insertBookingSql)) {
                ps.setString(1, booking.getBookingId());
                ps.setString(2, booking.getUser().getUserId());
                ps.setString(3, booking.getUser().getName());
                ps.setString(4, booking.getUser().getEmail());
                ps.setString(5, booking.getMovieId());
                ps.setString(6, booking.getMovieTitle());
                ps.setString(7, booking.getShowId());
                ps.setString(8, booking.getShowTime());
                String ticketType = booking.getTickets().isEmpty()
                        ? "REGULAR"
                        : booking.getTickets().get(0).getTicketType();
                ps.setString(9, ticketType);
                ps.setString(10, String.join(",", booking.getSeatNumbers()));
                ps.setDouble(11, booking.getTotalAmount());
                ps.setString(12, booking.getCouponCode());
                ps.setString(13, booking.getStatus());
                ps.executeUpdate();

                if (show != null) {
                    updateShowBookedSeats(conn, booking.getMovieId(), booking.getShowId(),
                            extractBookedSeatsString(show));
                }
                conn.commit();
            } catch (SQLException e) {
                conn.rollback();
                throw e;
            }
        } catch (SQLException e) {
            throw new IllegalStateException(getFriendlyErrorMessage(e), e);
        }
    }

    public static void cancelBookingAndUpdateShow(Booking booking, Show show) {
        initializeDatabase();
        String updateBookingSql = "UPDATE bookings SET status = ? WHERE booking_id = ?";

        try (Connection conn = getConnection()) {
            conn.setAutoCommit(false);
            try (PreparedStatement ps = conn.prepareStatement(updateBookingSql)) {
                ps.setString(1, booking.getStatus());
                ps.setString(2, booking.getBookingId());
                ps.executeUpdate();

                if (show != null) {
                    updateShowBookedSeats(conn, booking.getMovieId(), booking.getShowId(),
                            extractBookedSeatsString(show));
                }
                conn.commit();
            } catch (SQLException e) {
                conn.rollback();
                throw e;
            }
        } catch (SQLException e) {
            throw new IllegalStateException(getFriendlyErrorMessage(e), e);
        }
    }

    private static void updateShowBookedSeats(Connection conn, String movieId, String showId, String bookedSeats)
            throws SQLException {
        String sql = "UPDATE shows SET booked_seats = ? WHERE movie_id = ? AND show_id = ?";
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, bookedSeats);
            ps.setString(2, movieId);
            ps.setString(3, showId);
            ps.executeUpdate();
        }
    }

    private static String extractBookedSeatsString(Show show) {
        List<String> booked = new ArrayList<>();
        Seat[][] grid = show.getSeats();
        for (int r = 0; r < Show.ROWS; r++) {
            for (int c = 0; c < Show.COLS; c++) {
                if (grid[r][c].isBooked()) {
                    booked.add(grid[r][c].getSeatNumber());
                }
            }
        }
        return String.join(",", booked);
    }

    private static List<String> parseBookedSeatsString(String raw) {
        List<String> list = new ArrayList<>();
        if (raw == null || raw.trim().isEmpty()) {
            return list;
        }
        for (String token : raw.split("[,|]+")) {
            String trimmed = token.trim().toUpperCase();
            if (!trimmed.isEmpty()) {
                list.add(trimmed);
            }
        }
        return list;
    }

    private static List<Movie> createDefaultMovies() {
        List<Movie> defaults = new ArrayList<>();

        Movie m1 = new Movie("M1", "Interstellar", "Sci-Fi", 169);
        m1.addShow(new Show("S1", "10:00 AM"));
        m1.addShow(new Show("S2", "02:30 PM"));
        m1.addShow(new Show("S3", "07:00 PM"));

        Movie m2 = new Movie("M2", "Inception", "Action/Sci-Fi", 148);
        m2.addShow(new Show("S1", "11:15 AM"));
        m2.addShow(new Show("S2", "04:00 PM"));

        Movie m3 = new Movie("M3", "3 Idiots", "Comedy/Drama", 170);
        m3.addShow(new Show("S1", "01:00 PM"));
        m3.addShow(new Show("S2", "06:30 PM"));

        defaults.add(m1);
        defaults.add(m2);
        defaults.add(m3);
        return defaults;
    }
}
