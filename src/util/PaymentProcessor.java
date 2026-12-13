package util;

// Multithreading: Runnable task that simulates payment processing in a separate thread
public class PaymentProcessor implements Runnable {
    private final double amount;
    private boolean paymentSuccessful = false;

    public PaymentProcessor(double amount) {
        this.amount = amount;
    }

    public boolean isPaymentSuccessful() {
        return paymentSuccessful;
    }

    @Override
    public void run() {
        System.out.printf("%n[Payment Thread] Initiating payment of Rs. %.2f...%n", amount);
        try {
            Thread.sleep(500);
            System.out.println("[Payment Thread] Connecting to payment gateway...");
            Thread.sleep(500);
            System.out.println("[Payment Thread] Verifying transaction...");
            Thread.sleep(500);
            paymentSuccessful = true;
            System.out.println("[Payment Thread] Payment approved!");
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            paymentSuccessful = false;
            System.out.println("[Payment Thread] Payment was interrupted.");
        } finally {
            System.out.println("[Payment Thread] Payment process finished.");
        }
    }
}
