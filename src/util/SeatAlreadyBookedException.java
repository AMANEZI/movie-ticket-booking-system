package util;

// Custom Exception: Thrown when trying to book an already occupied seat
public class SeatAlreadyBookedException extends Exception {
    public SeatAlreadyBookedException(String message) {
        super(message);
    }
}
