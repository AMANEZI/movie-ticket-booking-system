package util;

// Custom Exception: Thrown when user provides invalid menu choice, seat, or input
public class InvalidInputException extends Exception {
    public InvalidInputException(String message) {
        super(message);
    }
}
