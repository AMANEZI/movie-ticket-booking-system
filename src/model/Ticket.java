package model;

// Inheritance & Abstraction: Abstract base class for different ticket types
public abstract class Ticket {
    protected String seatNumber;
    protected double basePrice;

    public Ticket(String seatNumber, double basePrice) {
        this.seatNumber = seatNumber;
        this.basePrice = basePrice;
    }

    public String getSeatNumber() {
        return seatNumber;
    }

    public void setSeatNumber(String seatNumber) {
        this.seatNumber = seatNumber;
    }

    public double getBasePrice() {
        return basePrice;
    }

    public void setBasePrice(double basePrice) {
        this.basePrice = basePrice;
    }

    // Abstract methods implemented by subclasses (Polymorphism)
    public abstract double calculatePrice();

    public abstract String getTicketType();
}
