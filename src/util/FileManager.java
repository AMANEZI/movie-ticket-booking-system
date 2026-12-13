package util;

import model.Booking;
import model.Movie;
import model.PremiumTicket;
import model.RegularTicket;
import model.Show;
import model.Ticket;
import model.User;

import java.io.BufferedReader;
import java.io.BufferedWriter;
import java.io.File;
import java.io.FileReader;
import java.io.FileWriter;
import java.io.IOException;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

// File Handling: Reads and writes movies and bookings to CSV files for persistence
public class FileManager {
    private static final String DATA_DIR = "data";
    private static final String MOVIES_FILE = DATA_DIR + File.separator + "movies.csv";
    private static final String BOOKINGS_FILE = DATA_DIR + File.separator + "bookings.csv";

    public static boolean hasMoviesCsv() {
        return new File(MOVIES_FILE).exists();
    }

    public static boolean hasBookingsCsv() {
        return new File(BOOKINGS_FILE).exists();
    }

    private static void ensureDataDirectory() {
        File dir = new File(DATA_DIR);
        if (!dir.exists()) {
            dir.mkdirs();
        }
    }

    public static void saveMovies(List<Movie> movies) {
        ensureDataDirectory();
        BufferedWriter writer = null;
        // Exception Handling: try-catch-finally ensures file stream is always closed
        try {
            writer = new BufferedWriter(new FileWriter(MOVIES_FILE));
            writer.write("movieId,title,genre,durationMinutes,shows");
            writer.newLine();

            for (Movie movie : movies) {
                StringBuilder showsBuilder = new StringBuilder();
                List<Show> shows = movie.getShows();
                for (int i = 0; i < shows.size(); i++) {
                    Show s = shows.get(i);
                    showsBuilder.append(s.getShowId()).append("|").append(s.getShowTime());
                    if (i < shows.size() - 1) {
                        showsBuilder.append(";");
                    }
                }
                String line = String.join(",",
                        movie.getMovieId(),
                        movie.getTitle(),
                        movie.getGenre(),
                        String.valueOf(movie.getDurationMinutes()),
                        showsBuilder.toString());
                writer.write(line);
                writer.newLine();
            }
        } catch (IOException e) {
            System.out.println("Error saving movies file: " + e.getMessage());
        } finally {
            if (writer != null) {
                try {
                    writer.close();
                } catch (IOException e) {
                    System.out.println("Error closing movies writer: " + e.getMessage());
                }
            }
        }
    }

    public static List<Movie> loadMovies() {
        ensureDataDirectory();
        File file = new File(MOVIES_FILE);
        if (!file.exists()) {
            List<Movie> defaults = createDefaultMovies();
            saveMovies(defaults);
            return defaults;
        }

        List<Movie> movies = new ArrayList<>();
        BufferedReader reader = null;
        try {
            reader = new BufferedReader(new FileReader(file));
            String line = reader.readLine(); // Skip CSV header
            while ((line = reader.readLine()) != null) {
                if (line.trim().isEmpty()) {
                    continue;
                }
                String[] parts = line.split(",", -1);
                if (parts.length < 5) {
                    continue;
                }
                String movieId = parts[0].trim();
                String title = parts[1].trim();
                String genre = parts[2].trim();
                int duration = Integer.parseInt(parts[3].trim());

                Movie movie = new Movie(movieId, title, genre, duration);
                String showsPart = parts[4].trim();
                if (!showsPart.isEmpty()) {
                    String[] showEntries = showsPart.split(";");
                    for (String entry : showEntries) {
                        String[] showFields = entry.split("\\|");
                        if (showFields.length == 2) {
                            movie.addShow(new Show(showFields[0].trim(), showFields[1].trim()));
                        }
                    }
                }
                movies.add(movie);
            }
        } catch (IOException | NumberFormatException e) {
            System.out.println("Error loading movies file: " + e.getMessage());
        } finally {
            if (reader != null) {
                try {
                    reader.close();
                } catch (IOException e) {
                    System.out.println("Error closing movies reader: " + e.getMessage());
                }
            }
        }
        return movies;
    }

    public static void saveBookings(List<Booking> bookings) {
        ensureDataDirectory();
        BufferedWriter writer = null;
        try {
            writer = new BufferedWriter(new FileWriter(BOOKINGS_FILE));
            writer.write("bookingId,userId,userName,userEmail,movieId,movieTitle,showId,showTime,ticketType,seats,totalAmount,couponCode,status");
            writer.newLine();

            for (Booking booking : bookings) {
                String ticketType = booking.getTickets().isEmpty()
                        ? "REGULAR"
                        : booking.getTickets().get(0).getTicketType();
                String seatsJoined = String.join("|", booking.getSeatNumbers());

                String line = String.join(",",
                        booking.getBookingId(),
                        booking.getUser().getUserId(),
                        booking.getUser().getName(),
                        booking.getUser().getEmail(),
                        booking.getMovieId(),
                        booking.getMovieTitle(),
                        booking.getShowId(),
                        booking.getShowTime(),
                        ticketType,
                        seatsJoined,
                        String.format(Locale.US, "%.2f", booking.getTotalAmount()),
                        booking.getCouponCode(),
                        booking.getStatus());
                writer.write(line);
                writer.newLine();
            }
        } catch (IOException e) {
            System.out.println("Error saving bookings file: " + e.getMessage());
        } finally {
            if (writer != null) {
                try {
                    writer.close();
                } catch (IOException e) {
                    System.out.println("Error closing bookings writer: " + e.getMessage());
                }
            }
        }
    }

    public static List<Booking> loadBookings() {
        ensureDataDirectory();
        List<Booking> bookings = new ArrayList<>();
        File file = new File(BOOKINGS_FILE);
        if (!file.exists()) {
            return bookings;
        }

        BufferedReader reader = null;
        try {
            reader = new BufferedReader(new FileReader(file));
            String line = reader.readLine(); // Skip CSV header
            while ((line = reader.readLine()) != null) {
                if (line.trim().isEmpty()) {
                    continue;
                }
                String[] parts = line.split(",", -1);
                if (parts.length < 13) {
                    continue;
                }

                String bookingId = parts[0].trim();
                User user = new User(parts[1].trim(), parts[2].trim(), parts[3].trim());
                String movieId = parts[4].trim();
                String movieTitle = parts[5].trim();
                String showId = parts[6].trim();
                String showTime = parts[7].trim();
                String ticketType = parts[8].trim();
                String seatsPart = parts[9].trim();
                double totalAmount = Double.parseDouble(parts[10].trim());
                String couponCode = parts[11].trim();
                String status = parts[12].trim();

                List<Ticket> tickets = new ArrayList<>();
                if (!seatsPart.isEmpty()) {
                    for (String seatNum : seatsPart.split("\\|")) {
                        if ("PREMIUM".equalsIgnoreCase(ticketType)) {
                            tickets.add(new PremiumTicket(seatNum.trim()));
                        } else {
                            tickets.add(new RegularTicket(seatNum.trim()));
                        }
                    }
                }

                bookings.add(new Booking(bookingId, user, movieId, movieTitle,
                        showId, showTime, tickets, totalAmount, couponCode, status));
            }
        } catch (IOException | NumberFormatException e) {
            System.out.println("Error loading bookings file: " + e.getMessage());
        } finally {
            if (reader != null) {
                try {
                    reader.close();
                } catch (IOException e) {
                    System.out.println("Error closing bookings reader: " + e.getMessage());
                }
            }
        }
        return bookings;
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
