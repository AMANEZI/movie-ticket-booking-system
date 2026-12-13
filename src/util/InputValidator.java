package util;

import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

// Input Validation: Central helper methods that throw InvalidInputException on bad input
public class InputValidator {

    public static String validateNonEmpty(String input, String fieldName) throws InvalidInputException {
        if (input == null || input.trim().isEmpty()) {
            throw new InvalidInputException(fieldName + " cannot be empty.");
        }
        String trimmed = input.trim();
        if (trimmed.contains(",") || trimmed.contains(";") || trimmed.contains("|")) {
            throw new InvalidInputException(fieldName + " cannot contain ',', ';', or '|'.");
        }
        return trimmed;
    }

    public static int validateIntInRange(String rawInput, int min, int max, String fieldName)
            throws InvalidInputException {
        if (rawInput == null || rawInput.trim().isEmpty()) {
            throw new InvalidInputException(fieldName + " cannot be empty.");
        }
        try {
            int value = Integer.parseInt(rawInput.trim());
            if (value < min || value > max) {
                throw new InvalidInputException(
                        fieldName + " must be between " + min + " and " + max + ".");
            }
            return value;
        } catch (NumberFormatException e) {
            throw new InvalidInputException(fieldName + " must be a valid whole number.");
        }
    }

    public static String validateEmail(String email) throws InvalidInputException {
        String cleaned = validateNonEmpty(email, "Email");
        if (!cleaned.contains("@") || !cleaned.contains(".") || cleaned.contains(" ")
                || cleaned.startsWith("@") || cleaned.endsWith("@") || cleaned.endsWith(".")) {
            throw new InvalidInputException("Please enter a valid email address (e.g., name@example.com).");
        }
        return cleaned;
    }

    public static List<String> parseSeatNumbers(String rawInput) throws InvalidInputException {
        if (rawInput == null || rawInput.trim().isEmpty()) {
            throw new InvalidInputException("Seat selection cannot be empty.");
        }
        String[] parts = rawInput.trim().split("[,\\s]+");
        Set<String> uniqueSeats = new LinkedHashSet<>();

        for (String part : parts) {
            if (!part.isEmpty()) {
                String seat = part.trim().toUpperCase();
                if (!uniqueSeats.add(seat)) {
                    throw new InvalidInputException("Duplicate seat selected: " + seat);
                }
            }
        }

        if (uniqueSeats.isEmpty()) {
            throw new InvalidInputException("Please select at least one seat.");
        }
        return new ArrayList<>(uniqueSeats);
    }
}
