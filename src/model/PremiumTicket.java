package model;

// Inheritance: PremiumTicket extends abstract Ticket with extra recliner/snack surcharge
public class PremiumTicket extends Ticket {
    private static final double REGULAR_BASE_PRICE = 150.0;
    private static final double PREMIUM_SURCHARGE = 100.0;

    public PremiumTicket(String seatNumber) {
        super(seatNumber, REGULAR_BASE_PRICE);
    }

    @Override
    public double calculatePrice() {
        return basePrice + PREMIUM_SURCHARGE;
    }

    @Override
    public String getTicketType() {
        return "PREMIUM";
    }
}
