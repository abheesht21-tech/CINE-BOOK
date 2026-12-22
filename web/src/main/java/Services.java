import java.sql.SQLException;
import java.util.List;
import java.util.Set;

/**
 * SERVICE LAYER - business rules and validation. The UI talks only to services,
 * services talk to DAOs, DAOs talk to the database (layered architecture).
 */
class AuthService {
    private final UserDao userDao = new UserDao();

    User login(String username, String password) throws AuthException {
        try {
            User user = userDao.find(username.trim(), password);
            if (user == null) throw new AuthException("Invalid username or password.");
            return user;
        } catch (SQLException e) {
            throw new AuthException("Database error: " + e.getMessage());
        }
    }

    void register(String fullName, String username, String password) throws AuthException {
        if (fullName.isBlank() || username.isBlank()) throw new AuthException("Name and username are required.");
        if (password.length() < 6) throw new AuthException("Password must be at least 6 characters.");
        try {
            userDao.create(fullName.trim(), username.trim(), password, Role.CUSTOMER);
        } catch (SQLException e) {
            throw new AuthException(String.valueOf(e.getMessage()).contains("UNIQUE")
                    ? "That username is already taken." : "Database error: " + e.getMessage());
        }
    }
}

class CinemaService {
    static final double GST_RATE = 0.18;
    static final List<String> THEATRES = List.of(
            "PVR Nexus Centre City",
            "PVR Mall of Mysore",
            "INOX Mall of Mysore",
            "DRC Cinemas"
    );

    private final MovieDao movieDao = new MovieDao();
    private final ShowDao showDao = new ShowDao();
    private final BookingDao bookingDao = new BookingDao();

    static double round2(double value) { return Math.round(value * 100.0) / 100.0; }
    static double gstOf(double subtotal) { return round2(subtotal * GST_RATE); }
    static double totalWithGst(double subtotal) { return round2(subtotal + gstOf(subtotal)); }
    static double subtotalFromTotal(double total) { return round2(total / (1.0 + GST_RATE)); }
    static double gstFromTotal(double total) { return round2(total - subtotalFromTotal(total)); }

    private static AppException db(SQLException e) { return new AppException("Database error: " + e.getMessage()); }

    // ----- browsing -----
    List<Movie> movies() throws AppException {
        try { return movieDao.all(); } catch (SQLException e) { throw db(e); }
    }

    List<Show> allShows() throws AppException {
        try { return showDao.all(); } catch (SQLException e) { throw db(e); }
    }

    List<Show> shows(int movieId) throws AppException {
        try { return showDao.all().stream().filter(s -> s.movie().id() == movieId).toList(); }
        catch (SQLException e) { throw db(e); }
    }

    Show showById(int id) throws AppException {
        try {
            for (Show s : showDao.all()) if (s.id() == id) return s;
        } catch (SQLException e) { throw db(e); }
        throw new AppException("Show not found.");
    }

    Set<String> bookedSeats(int showId) throws AppException {
        try { return bookingDao.bookedSeats(showId); } catch (SQLException e) { throw db(e); }
    }

    // ----- customer -----
    int book(User user, Show show, List<String> seats, String mode, String detail) throws AppException {
        if (seats.isEmpty()) throw new AppException("Select at least one seat.");
        if (seats.size() > 10) throw new AppException("You can book at most 10 seats at a time.");
        for (String seat : seats)
            if (!seat.matches("[A-E][1-8]")) throw new AppException("Invalid seat: " + seat);
        if (new java.util.HashSet<>(seats).size() != seats.size()) throw new AppException("Duplicate seats selected.");
        List<String> sortedSeats = seats.stream()
                .sorted(java.util.Comparator.comparingInt((String s) -> s.charAt(0))
                        .thenComparingInt(s -> Integer.parseInt(s.substring(1))))
                .toList();
        double subtotal = round2(show.price() * sortedSeats.size());
        double total = totalWithGst(subtotal);
        Payment payment = Payment.of(mode, total, detail);                         // factory
        payment.process();                                                         // polymorphic call
        try {
            return bookingDao.create(user.getId(), show.id(), sortedSeats, payment.amount(), payment.mode());
        } catch (SQLException e) {
            if (String.valueOf(e.getMessage()).contains("UNIQUE"))
                throw new SeatUnavailableException("Sorry, one of those seats was just taken. Please pick again.");
            throw db(e);
        }
    }

    Booking bookingById(int bookingId, User user) throws AppException {
        List<Booking> list = user.getRole() == Role.ADMIN ? allBookings() : bookingsOf(user.getId());
        for (Booking b : list) if (b.id() == bookingId) return b;
        throw new AppException("Booking not found.");
    }

    List<Booking> bookingsOf(int userId) throws AppException {
        try { return bookingDao.forUser(userId); } catch (SQLException e) { throw db(e); }
    }

    void cancel(int bookingId, int userId) throws AppException {
        try {
            if (!bookingDao.cancel(bookingId, userId)) throw new AppException("Booking not found.");
        } catch (SQLException e) { throw db(e); }
    }

    // ----- admin -----
    void addMovie(String title, String genre, String duration) throws AppException {
        if (title.isBlank()) throw new AppException("Movie title is required.");
        try {
            int mins = Integer.parseInt(duration.trim());
            if (mins <= 0 || mins > 600) throw new AppException("Duration must be between 1 and 600 minutes.");
            movieDao.add(title.trim(), genre.trim(), mins);
        } catch (NumberFormatException e) {
            throw new AppException("Duration must be a number of minutes.");
        } catch (SQLException e) { throw db(e); }
    }

    void deleteMovie(Movie movie) throws AppException {
        try { movieDao.delete(movie.id()); } catch (SQLException e) { throw db(e); }
    }

    void addShow(Movie movie, String theatre, String time, String price) throws AppException {
        if (movie == null || time.isBlank() || !THEATRES.contains(theatre))
            throw new AppException("Choose a movie, a Mysuru theatre, and enter the show time.");
        try {
            double p = Double.parseDouble(price.trim());
            if (p <= 0 || p > 50000) throw new AppException("Price must be greater than Rs.0.");
            showDao.add(movie.id(), theatre, time.trim(), round2(p));
        } catch (NumberFormatException e) {
            throw new AppException("Price must be a number.");
        } catch (SQLException e) { throw db(e); }
    }

    List<Booking> allBookings() throws AppException {
        try { return bookingDao.all(); } catch (SQLException e) { throw db(e); }
    }

    double revenue() throws AppException {
        try { return bookingDao.revenue(); } catch (SQLException e) { throw db(e); }
    }
}
