package model;

// Inheritance: RegularTicket extends abstract Ticket with standard pricing
public class RegularTicket extends Ticket {
    private static final double REGULAR_BASE_PRICE = 150.0;

    public RegularTicket(String seatNumber) {
        super(seatNumber, REGULAR_BASE_PRICE);
    }

    @Override
    public double calculatePrice() {
        return basePrice;
    }

    @Override
    public String getTicketType() {
        return "REGULAR";
    }
}
