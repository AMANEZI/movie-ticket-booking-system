package model;

import util.InvalidInputException;
import util.SeatAlreadyBookedException;

import java.util.List;

// OOP & Multithreading: Show manages a 2D seat layout and thread-safe booking
public class Show {
    public static final int ROWS = 4; // Rows A to D
    public static final int COLS = 5; // Columns 1 to 5

    private String showId;
    private String showTime;
    private Seat[][] seats;

    public Show(String showId, String showTime) {
        this.showId = showId;
        this.showTime = showTime;
        this.seats = new Seat[ROWS][COLS];
        initializeSeats();
    }

    private void initializeSeats() {
        for (int r = 0; r < ROWS; r++) {
            char rowLabel = (char) ('A' + r);
            for (int c = 0; c < COLS; c++) {
                String seatCode = rowLabel + String.valueOf(c + 1);
                seats[r][c] = new Seat(seatCode);
            }
        }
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

    public Seat[][] getSeats() {
        return seats;
    }

    // Multithreading: synchronized method prevents two threads from double-booking the same seat
    public synchronized void bookSeats(List<String> seatNumbers)
            throws SeatAlreadyBookedException, InvalidInputException {

        // Pass 1: Validate all seats exist and are available before modifying any state
        for (String seatNum : seatNumbers) {
            Seat seat = findSeat(seatNum);
            if (seat == null) {
                throw new InvalidInputException("Invalid seat number: " + seatNum + " (Valid: A1 to D5)");
            }
            if (seat.isBooked()) {
                throw new SeatAlreadyBookedException("Seat " + seatNum + " is already booked!");
            }
        }

        // Pass 2: Mark all selected seats as booked
        for (String seatNum : seatNumbers) {
            Seat seat = findSeat(seatNum);
            seat.setBooked(true);
        }
    }

    // Releases seats when a booking is cancelled or payment fails
    public synchronized void releaseSeats(List<String> seatNumbers) {
        for (String seatNum : seatNumbers) {
            Seat seat = findSeat(seatNum);
            if (seat != null) {
                seat.setBooked(false);
            }
        }
    }

    public Seat findSeat(String seatNumber) {
        if (seatNumber == null) {
            return null;
        }
        String target = seatNumber.trim().toUpperCase();
        for (int r = 0; r < ROWS; r++) {
            for (int c = 0; c < COLS; c++) {
                if (seats[r][c].getSeatNumber().equals(target)) {
                    return seats[r][c];
                }
            }
        }
        return null;
    }

    public int getAvailableSeatCount() {
        int count = 0;
        for (int r = 0; r < ROWS; r++) {
            for (int c = 0; c < COLS; c++) {
                if (!seats[r][c].isBooked()) {
                    count++;
                }
            }
        }
        return count;
    }

    // Displays seat layout in console showing available vs booked seats
    public void displaySeatLayout() {
        System.out.println("\n========= SEAT LAYOUT (" + showTime + ") =========");
        System.out.println("              [  SCREEN THIS WAY  ]");
        System.out.println();
        for (int r = 0; r < ROWS; r++) {
            char rowLabel = (char) ('A' + r);
            System.out.print("Row " + rowLabel + " :  ");
            for (int c = 0; c < COLS; c++) {
                System.out.print(seats[r][c] + "  ");
            }
            System.out.println();
        }
        System.out.println("\nLegend: [A1] = Available   [XX] = Booked");
        System.out.println("================================================");
    }
}
