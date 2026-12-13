package main;

import model.Booking;
import model.Movie;
import model.Show;
import model.User;
import service.BookingService;
import service.MovieService;
import util.InputValidator;
import util.InvalidInputException;
import util.SeatAlreadyBookedException;

import java.util.ArrayList;
import java.util.List;
import java.util.Scanner;

// Main Package: Menu-driven command-line interface for Movie Ticket Booking System
public class MovieBookingApp {
    private static final Scanner scanner = new Scanner(System.in);
    private static MovieService movieService;
    private static BookingService bookingService;
    private static User currentUser;

    public static void main(String[] args) {
        System.out.println("=================================================");
        System.out.println("     WELCOME TO MOVIE TICKET BOOKING SYSTEM      ");
        System.out.println("=================================================");

        // Exception Handling: try-catch-finally around database startup and main loop
        try {
            movieService = new MovieService();
            bookingService = new BookingService(movieService);
            setupUserProfile();
            runMainMenu();
        } catch (Exception e) {
            System.out.println("Error: " + e.getMessage());
        } finally {
            scanner.close();
            System.out.println("Thank you for using Movie Ticket Booking System. Goodbye!");
        }
    }

    private static void setupUserProfile() {
        String name;
        while (true) {
            try {
                System.out.print("Enter your name: ");
                name = InputValidator.validateNonEmpty(scanner.nextLine(), "Name");
                break;
            } catch (InvalidInputException e) {
                System.out.println("Input Error: " + e.getMessage());
            }
        }

        String email;
        while (true) {
            try {
                System.out.print("Enter your email: ");
                email = InputValidator.validateEmail(scanner.nextLine());
                break;
            } catch (InvalidInputException e) {
                System.out.println("Input Error: " + e.getMessage());
            }
        }

        currentUser = new User("U1", name, email);
        System.out.println("Welcome, " + currentUser.getName() + "!\n");
    }

    private static void runMainMenu() {
        boolean running = true;
        while (running) {
            printMenu();
            try {
                System.out.print("Choose an option (1-6): ");
                int choice = InputValidator.validateIntInRange(scanner.nextLine(), 1, 6, "Menu choice");

                switch (choice) {
                    case 1:
                        movieService.displayMoviesAndShows();
                        break;
                    case 2:
                        handleBookTickets();
                        break;
                    case 3:
                        handleCancelBooking();
                        break;
                    case 4:
                        handleViewMyBookings();
                        break;
                    case 5:
                        handleAdminMenu();
                        break;
                    case 6:
                        running = false;
                        break;
                }
            } catch (InvalidInputException e) {
                System.out.println("Error: " + e.getMessage());
            }
        }
    }

    private static void printMenu() {
        System.out.println("\n================ MAIN MENU ================");
        System.out.println("1. View movies and showtimes");
        System.out.println("2. Book tickets");
        System.out.println("3. Cancel booking");
        System.out.println("4. View my bookings");
        System.out.println("5. Admin: add / remove movie");
        System.out.println("6. Exit");
        System.out.println("===========================================");
    }

    private static void handleBookTickets() {
        movieService.displayMoviesAndShows();
        if (movieService.getAllMovies().isEmpty()) {
            return;
        }

        try {
            System.out.print("Enter Movie ID (e.g., M1): ");
            String movieId = InputValidator.validateNonEmpty(scanner.nextLine(), "Movie ID");
            Movie selectedMovie = movieService.findMovieById(movieId);
            if (selectedMovie == null) {
                throw new InvalidInputException("Movie not found with ID: " + movieId);
            }

            System.out.print("Enter Show ID (e.g., S1): ");
            String showId = InputValidator.validateNonEmpty(scanner.nextLine(), "Show ID");
            Show selectedShow = selectedMovie.findShowById(showId);
            if (selectedShow == null) {
                throw new InvalidInputException("Show not found with ID: " + showId);
            }

            // Show seat layout in console before seat selection
            selectedShow.displaySeatLayout();

            System.out.print("Enter seat numbers separated by comma (e.g., A1, A2): ");
            List<String> seats = InputValidator.parseSeatNumbers(scanner.nextLine());

            System.out.println("Select Ticket Type:");
            System.out.println("1. Regular (Rs. 150 per seat)");
            System.out.println("2. Premium (Rs. 250 per seat)");
            System.out.print("Enter choice (1 or 2): ");
            int typeChoice = InputValidator.validateIntInRange(scanner.nextLine(), 1, 2, "Ticket type");
            String ticketType = (typeChoice == 1) ? "REGULAR" : "PREMIUM";

            System.out.print("Enter coupon code (SAVE10 / MOVIE20) or press Enter to skip: ");
            String coupon = scanner.nextLine().trim();

            // Calls overloaded bookTicket method based on whether a coupon was entered
            Booking booking;
            if (coupon.isEmpty()) {
                booking = bookingService.bookTicket(currentUser, selectedMovie, selectedShow, seats, ticketType);
            } else {
                booking = bookingService.bookTicket(currentUser, selectedMovie, selectedShow, seats, ticketType, coupon);
            }

            System.out.println("\nBooking Confirmed!");
            booking.displaySummary();
        } catch (SeatAlreadyBookedException | InvalidInputException | IllegalStateException e) {
            System.out.println("Booking Failed: " + e.getMessage());
        }
    }

    private static void handleCancelBooking() {
        List<Booking> userBookings = bookingService.getBookingsForUser(currentUser);
        List<Booking> activeBookings = new ArrayList<>();
        for (Booking b : userBookings) {
            if ("CONFIRMED".equalsIgnoreCase(b.getStatus())) {
                activeBookings.add(b);
            }
        }

        if (activeBookings.isEmpty()) {
            System.out.println("\nYou have no active bookings to cancel.");
            return;
        }

        System.out.println("\nYour Active Bookings:");
        for (Booking b : activeBookings) {
            b.displaySummary();
        }

        try {
            System.out.print("Enter Booking ID to cancel (e.g., B101): ");
            String bookingId = InputValidator.validateNonEmpty(scanner.nextLine(), "Booking ID");
            Booking cancelled = bookingService.cancelBooking(bookingId, currentUser);
            System.out.println("Booking " + cancelled.getBookingId() + " has been cancelled and seats released.");
        } catch (InvalidInputException | IllegalStateException e) {
            System.out.println("Cancellation Error: " + e.getMessage());
        }
    }

    private static void handleViewMyBookings() {
        List<Booking> myBookings = bookingService.getBookingsForUser(currentUser);
        System.out.println("\n============= MY BOOKINGS (" + currentUser.getName() + ") =============");
        if (myBookings.isEmpty()) {
            System.out.println("No bookings found for " + currentUser.getEmail());
            return;
        }
        for (Booking booking : myBookings) {
            booking.displaySummary();
        }
    }

    private static void handleAdminMenu() {
        System.out.println("\n--- ADMIN MENU ---");
        System.out.println("1. Add Movie");
        System.out.println("2. Remove Movie");
        System.out.println("3. Back to Main Menu");
        try {
            System.out.print("Choose an option (1-3): ");
            int choice = InputValidator.validateIntInRange(scanner.nextLine(), 1, 3, "Admin choice");

            if (choice == 1) {
                addMovieFlow();
            } else if (choice == 2) {
                removeMovieFlow();
            }
        } catch (InvalidInputException | IllegalStateException e) {
            System.out.println("Admin Error: " + e.getMessage());
        }
    }

    private static void addMovieFlow() throws InvalidInputException {
        System.out.print("Enter movie title: ");
        String title = InputValidator.validateNonEmpty(scanner.nextLine(), "Movie title");

        System.out.print("Enter genre: ");
        String genre = InputValidator.validateNonEmpty(scanner.nextLine(), "Genre");

        System.out.print("Enter duration in minutes (30-360): ");
        int duration = InputValidator.validateIntInRange(scanner.nextLine(), 30, 360, "Duration");

        System.out.print("How many showtimes to add (1-5)? ");
        int showCount = InputValidator.validateIntInRange(scanner.nextLine(), 1, 5, "Showtime count");

        List<String> showTimes = new ArrayList<>();
        for (int i = 1; i <= showCount; i++) {
            System.out.print("Enter showtime #" + i + " (e.g., 09:30 PM): ");
            showTimes.add(InputValidator.validateNonEmpty(scanner.nextLine(), "Showtime"));
        }

        Movie added = movieService.addMovie(title, genre, duration, showTimes);
        System.out.println("Movie added successfully with ID: " + added.getMovieId());
    }

    private static void removeMovieFlow() throws InvalidInputException {
        movieService.displayMoviesAndShows();
        if (movieService.getAllMovies().isEmpty()) {
            return;
        }
        System.out.print("Enter Movie ID to remove: ");
        String movieId = InputValidator.validateNonEmpty(scanner.nextLine(), "Movie ID");
        Movie removed = movieService.removeMovie(movieId);
        System.out.println("Removed movie: " + removed.getTitle() + " (" + removed.getMovieId() + ")");
    }
}
