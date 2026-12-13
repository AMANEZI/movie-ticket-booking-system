package service;

import model.Booking;
import model.Movie;
import model.PremiumTicket;
import model.RegularTicket;
import model.Seat;
import model.Show;
import model.Ticket;
import model.User;
import util.DatabaseManager;
import util.InvalidInputException;
import util.PaymentProcessor;
import util.SeatAlreadyBookedException;

import java.util.ArrayList;
import java.util.List;

// Service Layer: Handles booking, cancellation, method overloading, and payment threads
public class BookingService {
    private final List<Booking> bookings;
    private final MovieService movieService;

    public BookingService(MovieService movieService) {
        this.movieService = movieService;
        this.bookings = DatabaseManager.loadBookings();
        restoreBookedSeatsFromHistory();
    }

    // Ensures confirmed booking seats are marked booked in memory
    private void restoreBookedSeatsFromHistory() {
        for (Booking booking : bookings) {
            if (!"CONFIRMED".equalsIgnoreCase(booking.getStatus())) {
                continue;
            }
            Movie movie = movieService.findMovieById(booking.getMovieId());
            if (movie == null) {
                continue;
            }
            Show show = movie.findShowById(booking.getShowId());
            if (show == null) {
                continue;
            }
            for (String seatNum : booking.getSeatNumbers()) {
                Seat seat = show.findSeat(seatNum);
                if (seat != null && !seat.isBooked()) {
                    seat.setBooked(true);
                }
            }
        }
    }

    // Method Overloading (1): Standard ticket booking without a coupon code
    public Booking bookTicket(User user, Movie movie, Show show,
                              List<String> seatNumbers, String ticketType)
            throws SeatAlreadyBookedException, InvalidInputException {
        return bookTicket(user, movie, show, seatNumbers, ticketType, null);
    }

    // Method Overloading (2): Ticket booking with an optional coupon code
    public Booking bookTicket(User user, Movie movie, Show show,
                              List<String> seatNumbers, String ticketType, String couponCode)
            throws SeatAlreadyBookedException, InvalidInputException {

        if (movie == null || show == null) {
            throw new InvalidInputException("Invalid movie or show selection.");
        }
        if (seatNumbers == null || seatNumbers.isEmpty()) {
            throw new InvalidInputException("Please select at least one seat.");
        }

        double discountRate = validateAndGetDiscount(couponCode);
        List<Ticket> tickets = createTickets(seatNumbers, ticketType);

        double subtotal = 0.0;
        for (Ticket ticket : tickets) {
            subtotal += ticket.calculatePrice(); // Polymorphism: Regular vs Premium price
        }
        double finalAmount = subtotal * (1.0 - discountRate);

        // Step 1: Synchronized seat reservation prevents double booking
        show.bookSeats(seatNumbers);

        // Step 2: Run simulated payment on a separate thread
        PaymentProcessor processor = new PaymentProcessor(finalAmount);
        Thread paymentThread = new Thread(processor, "Payment-Thread");
        paymentThread.start();

        try {
            paymentThread.join();
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            show.releaseSeats(seatNumbers);
            throw new InvalidInputException("Booking interrupted during payment.");
        }

        if (!processor.isPaymentSuccessful()) {
            show.releaseSeats(seatNumbers);
            throw new InvalidInputException("Payment failed. Seats have been released.");
        }

        // Step 3: Create and persist booking to MySQL
        String bookingId = generateNextBookingId();
        String appliedCoupon = (couponCode == null || couponCode.trim().isEmpty())
                ? "NONE"
                : couponCode.trim().toUpperCase();

        Booking booking = new Booking(
                bookingId,
                user,
                movie.getMovieId(),
                movie.getTitle(),
                show.getShowId(),
                show.getShowTime(),
                tickets,
                finalAmount,
                appliedCoupon,
                "CONFIRMED"
        );

        try {
            DatabaseManager.saveBookingAndUpdateShow(booking, show);
        } catch (RuntimeException e) {
            show.releaseSeats(seatNumbers);
            throw e;
        }
        bookings.add(booking);
        return booking;
    }

    public Booking cancelBooking(String bookingId, User currentUser) throws InvalidInputException {
        Booking target = null;
        for (Booking booking : bookings) {
            if (booking.getBookingId().equalsIgnoreCase(bookingId.trim())
                    && booking.getUser().getEmail().equalsIgnoreCase(currentUser.getEmail())) {
                target = booking;
                break;
            }
        }

        if (target == null) {
            throw new InvalidInputException("No booking found with ID '" + bookingId + "' for your account.");
        }
        if ("CANCELLED".equalsIgnoreCase(target.getStatus())) {
            throw new InvalidInputException("Booking " + target.getBookingId() + " is already cancelled.");
        }

        Show show = null;
        Movie movie = movieService.findMovieById(target.getMovieId());
        if (movie != null) {
            show = movie.findShowById(target.getShowId());
            if (show != null) {
                show.releaseSeats(target.getSeatNumbers());
            }
        }

        target.setStatus("CANCELLED");
        try {
            DatabaseManager.cancelBookingAndUpdateShow(target, show);
        } catch (RuntimeException e) {
            target.setStatus("CONFIRMED");
            if (show != null) {
                try {
                    show.bookSeats(target.getSeatNumbers());
                } catch (SeatAlreadyBookedException ignored) {
                }
            }
            throw e;
        }
        return target;
    }

    public List<Booking> getBookingsForUser(User user) {
        List<Booking> result = new ArrayList<>();
        for (Booking booking : bookings) {
            if (booking.getUser().getEmail().equalsIgnoreCase(user.getEmail())) {
                result.add(booking);
            }
        }
        return result;
    }

    private List<Ticket> createTickets(List<String> seatNumbers, String ticketType)
            throws InvalidInputException {
        List<Ticket> tickets = new ArrayList<>();
        if ("REGULAR".equalsIgnoreCase(ticketType) || "1".equals(ticketType)) {
            for (String seat : seatNumbers) {
                tickets.add(new RegularTicket(seat));
            }
        } else if ("PREMIUM".equalsIgnoreCase(ticketType) || "2".equals(ticketType)) {
            for (String seat : seatNumbers) {
                tickets.add(new PremiumTicket(seat));
            }
        } else {
            throw new InvalidInputException("Invalid ticket type. Choose Regular or Premium.");
        }
        return tickets;
    }

    private double validateAndGetDiscount(String couponCode) throws InvalidInputException {
        if (couponCode == null || couponCode.trim().isEmpty()) {
            return 0.0;
        }
        String code = couponCode.trim().toUpperCase();
        if ("SAVE10".equals(code)) {
            return 0.10;
        } else if ("MOVIE20".equals(code)) {
            return 0.20;
        } else {
            throw new InvalidInputException("Invalid coupon code '" + couponCode + "'. Try SAVE10 or MOVIE20.");
        }
    }

    private String generateNextBookingId() {
        int maxNum = 100;
        for (Booking booking : bookings) {
            String id = booking.getBookingId();
            if (id.startsWith("B")) {
                try {
                    int num = Integer.parseInt(id.substring(1));
                    if (num > maxNum) {
                        maxNum = num;
                    }
                } catch (NumberFormatException ignored) {
                }
            }
        }
        return "B" + (maxNum + 1);
    }
}
