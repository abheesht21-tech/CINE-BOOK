/**
 * PAYMENT - Abstraction, Inheritance, Polymorphism + Factory pattern.
 * Payment.of(...) decides which subclass to create; callers only use Payment.
 */
abstract class Payment {
    private final double amount;

    Payment(double amount) { this.amount = amount; }

    double amount() { return amount; }
    abstract String mode();
    abstract void process() throws PaymentException;     // validates / charges

    static Payment of(String mode, double amount, String detail) {
        switch (mode) {
            case "Card": return new CardPayment(amount, detail);
            case "UPI":  return new UpiPayment(amount, detail);
            default:     return new CashPayment(amount);
        }
    }
}

class CardPayment extends Payment {
    private final String number;

    CardPayment(double amount, String number) { super(amount); this.number = number; }

    @Override String mode() { return "Card"; }

    @Override void process() throws PaymentException {
        if (!number.matches("\\d{16}")) throw new PaymentException("Card number must be exactly 16 digits.");
        // a real system would call a payment gateway here
    }
}

class UpiPayment extends Payment {
    private final String upiId;

    UpiPayment(double amount, String upiId) { super(amount); this.upiId = upiId; }

    @Override String mode() { return "UPI"; }

    @Override void process() throws PaymentException {
        if (!upiId.matches("[\\w.\\-]+@\\w+")) throw new PaymentException("Enter a valid UPI ID like name@bank.");
    }
}

class CashPayment extends Payment {
    CashPayment(double amount) { super(amount); }

    @Override String mode() { return "Cash"; }

    @Override void process() { /* paid at the counter */ }
}
