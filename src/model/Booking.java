package model;

import java.util.ArrayList;
import java.util.List;

// OOP & Encapsulation: Represents a confirmed or cancelled ticket booking
public class Booking {
    private String bookingId;
    private User user;
    private String movieId;
    private String movieTitle;
    private String showId;
    private String showTime;
    private List<Ticket> tickets;
    private double totalAmount;
    private String couponCode;
    private String status; // CONFIRMED or CANCELLED

    public Booking(String bookingId, User user, String movieId, String movieTitle,
                   String showId, String showTime, List<Ticket> tickets,
                   double totalAmount, String couponCode, String status) {
        this.bookingId = bookingId;
        this.user = user;
        this.movieId = movieId;
        this.movieTitle = movieTitle;
        this.showId = showId;
        this.showTime = showTime;
        this.tickets = tickets;
        this.totalAmount = totalAmount;
        this.couponCode = (couponCode == null || couponCode.isEmpty()) ? "NONE" : couponCode;
        this.status = status;
    }

    public String getBookingId() {
        return bookingId;
    }

    public void setBookingId(String bookingId) {
        this.bookingId = bookingId;
    }

    public User getUser() {
        return user;
    }

    public void setUser(User user) {
        this.user = user;
    }

    public String getMovieId() {
        return movieId;
    }

    public void setMovieId(String movieId) {
        this.movieId = movieId;
    }

    public String getMovieTitle() {
        return movieTitle;
    }

    public void setMovieTitle(String movieTitle) {
        this.movieTitle = movieTitle;
    }

    public String getShowId() {
        return showId;
    }

    public void setShowId(String showId) {
        this.showId = showId;
    }

    public String getShowTime() {
        return showTime;
    }

    public void setShowTime(String showTime) {
        this.showTime = showTime;
    }

    public List<Ticket> getTickets() {
        return tickets;
    }

    public void setTickets(List<Ticket> tickets) {
        this.tickets = tickets;
    }

    public double getTotalAmount() {
        return totalAmount;
    }

    public void setTotalAmount(double totalAmount) {
        this.totalAmount = totalAmount;
    }

    public String getCouponCode() {
        return couponCode;
    }

    public void setCouponCode(String couponCode) {
        this.couponCode = couponCode;
    }

    public String getStatus() {
        return status;
    }

    public void setStatus(String status) {
        this.status = status;
    }

    public List<String> getSeatNumbers() {
        List<String> seatNums = new ArrayList<>();
        for (Ticket ticket : tickets) {
            seatNums.add(ticket.getSeatNumber());
        }
        return seatNums;
    }

    public void displaySummary() {
        String ticketType = tickets.isEmpty() ? "N/A" : tickets.get(0).getTicketType();
        System.out.println("--------------------------------------------------");
        System.out.println("Booking ID  : " + bookingId + " [" + status + "]");
        System.out.println("Movie       : " + movieTitle + " (" + movieId + ")");
        System.out.println("Showtime    : " + showTime + " (" + showId + ")");
        System.out.println("Seats       : " + String.join(", ", getSeatNumbers()) + " (" + ticketType + ")");
        System.out.println("Coupon      : " + couponCode);
        System.out.printf("Total Paid  : Rs. %.2f%n", totalAmount);
        System.out.println("--------------------------------------------------");
    }
}
