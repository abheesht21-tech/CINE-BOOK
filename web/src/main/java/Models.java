/**
 * MODEL LAYER - plain data classes.
 *  - Inheritance + Polymorphism : User -> Admin / Customer
 *  - Encapsulation              : private fields + getters in User
 *  - Custom exception hierarchy : AppException -> Auth / Payment / SeatUnavailable
 *  - Records (Java 16+)         : immutable data carriers (Movie, Show, Booking)
 */
enum Role { ADMIN, CUSTOMER }

class AppException extends Exception {
    AppException(String message) { super(message); }
}
class AuthException extends AppException {
    AuthException(String message) { super(message); }
}
class PaymentException extends AppException {
    PaymentException(String message) { super(message); }
}
class SeatUnavailableException extends AppException {
    SeatUnavailableException(String message) { super(message); }
}

abstract class User {
    private final int id;
    private final String username, fullName;

    User(int id, String username, String fullName) {
        this.id = id;
        this.username = username;
        this.fullName = fullName;
    }

    int getId() { return id; }
    String getUsername() { return username; }
    String getFullName() { return fullName; }
    abstract Role getRole();
}

class Admin extends User {
    Admin(int id, String username, String fullName) { super(id, username, fullName); }
    @Override Role getRole() { return Role.ADMIN; }
}

class Customer extends User {
    Customer(int id, String username, String fullName) { super(id, username, fullName); }
    @Override Role getRole() { return Role.CUSTOMER; }
}

record Movie(int id, String title, String genre, int duration) {
    @Override public String toString() { return title + " (" + duration + " min)"; }
}

record Show(int id, Movie movie, String theatre, String time, double price) {
    @Override public String toString() { return theatre + "  |  " + time + "  -  Rs." + (int) price; }
}

record Booking(int id, String customer, String movie, String time, String seats,
               double total, String mode, String created, String theatre) {
    @Override public String toString() {
        return "#" + id + "  " + customer + "  |  " + movie + "  " + theatre + "  " + time
                + "  |  " + seats + "  |  Rs." + (int) total + "  |  " + mode;
    }
}
