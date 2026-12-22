import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.sql.*;
import java.time.LocalDateTime;
import java.util.*;

/**
 * DATA LAYER - all SQL lives here (DAO pattern). Uses SQLite via JDBC.
 * PreparedStatements everywhere -> safe from SQL injection.
 */
class Database {
    static Connection connect() throws SQLException {
        Connection c = DriverManager.getConnection("jdbc:sqlite:movies.db");
        try (Statement st = c.createStatement()) { st.execute("PRAGMA foreign_keys = ON"); st.execute("PRAGMA busy_timeout = 5000"); }
        return c;
    }

    static void init() throws SQLException {
        try (Connection c = connect(); Statement st = c.createStatement()) {
            st.execute("CREATE TABLE IF NOT EXISTS users(id INTEGER PRIMARY KEY AUTOINCREMENT, "
                    + "username TEXT UNIQUE NOT NULL, full_name TEXT NOT NULL, salt TEXT NOT NULL, "
                    + "password_hash TEXT NOT NULL, role TEXT NOT NULL)");
            st.execute("CREATE TABLE IF NOT EXISTS movies(id INTEGER PRIMARY KEY AUTOINCREMENT, "
                    + "title TEXT NOT NULL, genre TEXT, duration INTEGER)");
            st.execute("CREATE TABLE IF NOT EXISTS shows(id INTEGER PRIMARY KEY AUTOINCREMENT, "
                    + "movie_id INTEGER NOT NULL REFERENCES movies(id) ON DELETE CASCADE, "
                    + "show_time TEXT NOT NULL, price REAL NOT NULL, "
                    + "theatre TEXT NOT NULL DEFAULT 'PVR Nexus Centre City')");
            st.execute("CREATE TABLE IF NOT EXISTS bookings(id INTEGER PRIMARY KEY AUTOINCREMENT, "
                    + "user_id INTEGER NOT NULL REFERENCES users(id), "
                    + "show_id INTEGER NOT NULL REFERENCES shows(id) ON DELETE CASCADE, "
                    + "total REAL NOT NULL, mode TEXT NOT NULL, created TEXT NOT NULL)");
            // UNIQUE(show_id, seat) is what makes double booking impossible, even with 2 users at once
            st.execute("CREATE TABLE IF NOT EXISTS booking_seats(booking_id INTEGER NOT NULL "
                    + "REFERENCES bookings(id) ON DELETE CASCADE, show_id INTEGER NOT NULL, "
                    + "seat TEXT NOT NULL, UNIQUE(show_id, seat))");
            ensureColumn(c, "shows", "theatre", "TEXT NOT NULL DEFAULT 'PVR Nexus Centre City'");
        }
        UserDao users = new UserDao();
        if (users.count() == 0) users.create("Administrator", "admin", System.getenv().getOrDefault("ADMIN_PASSWORD", "admin123"), Role.ADMIN);

        MovieDao movies = new MovieDao();
        if (movies.all().isEmpty()) {                                   // sample data on first run
            ShowDao shows = new ShowDao();
            int m1 = movies.add("Interstellar", "Sci-Fi", 169);
            int m2 = movies.add("KGF Chapter 2", "Action", 168);
            int m3 = movies.add("3 Idiots", "Comedy", 170);
            shows.add(m1, "PVR Nexus Centre City", "Today 6:30 PM", 250);
            shows.add(m1, "PVR Mall of Mysore", "Tomorrow 10:00 AM", 180);
            shows.add(m2, "DRC Cinemas", "Today 9:00 PM", 220);
            shows.add(m3, "INOX Mall of Mysore", "Tomorrow 2:00 PM", 150);
        }

        ShowDao shows = new ShowDao();
        String[][] newMovies = {
                {"Dune: Part Two", "Sci-Fi / Adventure", "166", "240"},
                {"Spider-Man: No Way Home", "Action / Adventure", "148", "260"},
                {"Avengers: Doomsday", "Action / Sci-Fi", "150", "280"}
        };
        for (String[] seed : newMovies) {
            Movie movie = null;
            for (Movie current : movies.all()) {
                if (current.title().equalsIgnoreCase(seed[0])) {
                    movie = current;
                    break;
                }
            }
            if (movie == null) {
                int id = movies.add(seed[0], seed[1], Integer.parseInt(seed[2]));
                movie = new Movie(id, seed[0], seed[1], Integer.parseInt(seed[2]));
            }
            boolean hasShow = false;
            for (Show show : shows.all()) {
                if (show.movie().id() == movie.id()) {
                    hasShow = true;
                    break;
                }
            }
            if (!hasShow) {
                double price = Double.parseDouble(seed[3]);
                shows.add(movie.id(), "PVR Nexus Centre City", "Today 6:30 PM", price);
                shows.add(movie.id(), "PVR Mall of Mysore", "Tomorrow 6:00 PM", price - 20);
                shows.add(movie.id(), "INOX Mall of Mysore", "Today 9:00 PM", price);
                shows.add(movie.id(), "DRC Cinemas", "Tomorrow 2:00 PM", price - 10);
            }
        }
    }

    private static void ensureColumn(Connection c, String table, String column, String definition) throws SQLException {
        boolean found = false;
        try (Statement st = c.createStatement(); ResultSet rs = st.executeQuery("PRAGMA table_info(" + table + ")")) {
            while (rs.next()) if (column.equals(rs.getString("name"))) found = true;
        }
        if (!found) {
            try (Statement st = c.createStatement()) {
                st.execute("ALTER TABLE " + table + " ADD COLUMN " + column + " " + definition);
            }
        }
    }
}

class UserDao {
    static String hash(String salt, String password) {
        try {
            byte[] d = MessageDigest.getInstance("SHA-256").digest((salt + password).getBytes(StandardCharsets.UTF_8));
            return HexFormat.of().formatHex(d);
        } catch (NoSuchAlgorithmException e) { throw new IllegalStateException(e); }
    }

    int count() throws SQLException {
        try (Connection c = Database.connect(); Statement st = c.createStatement();
             ResultSet rs = st.executeQuery("SELECT COUNT(*) FROM users")) {
            return rs.next() ? rs.getInt(1) : 0;
        }
    }

    void create(String fullName, String username, String password, Role role) throws SQLException {
        String salt = UUID.randomUUID().toString();
        try (Connection c = Database.connect(); PreparedStatement ps = c.prepareStatement(
                "INSERT INTO users(username, full_name, salt, password_hash, role) VALUES(?,?,?,?,?)")) {
            ps.setString(1, username);
            ps.setString(2, fullName);
            ps.setString(3, salt);
            ps.setString(4, hash(salt, password));
            ps.setString(5, role.name());
            ps.executeUpdate();
        }
    }

    /** Returns the user if the credentials match, otherwise null. */
    User find(String username, String password) throws SQLException {
        try (Connection c = Database.connect(); PreparedStatement ps = c.prepareStatement(
                "SELECT id, full_name, salt, password_hash, role FROM users WHERE username = ?")) {
            ps.setString(1, username);
            try (ResultSet rs = ps.executeQuery()) {
                if (!rs.next() || !hash(rs.getString(3), password).equals(rs.getString(4))) return null;
                return Role.valueOf(rs.getString(5)) == Role.ADMIN
                        ? new Admin(rs.getInt(1), username, rs.getString(2))
                        : new Customer(rs.getInt(1), username, rs.getString(2));   // polymorphic creation
            }
        }
    }
}

class MovieDao {
    List<Movie> all() throws SQLException {
        List<Movie> list = new ArrayList<>();
        try (Connection c = Database.connect(); Statement st = c.createStatement();
             ResultSet rs = st.executeQuery("SELECT id, title, genre, duration FROM movies ORDER BY title")) {
            while (rs.next()) list.add(new Movie(rs.getInt(1), rs.getString(2), rs.getString(3), rs.getInt(4)));
        }
        return list;
    }

    int add(String title, String genre, int duration) throws SQLException {
        try (Connection c = Database.connect(); PreparedStatement ps = c.prepareStatement(
                "INSERT INTO movies(title, genre, duration) VALUES(?,?,?)", Statement.RETURN_GENERATED_KEYS)) {
            ps.setString(1, title);
            ps.setString(2, genre);
            ps.setInt(3, duration);
            ps.executeUpdate();
            try (ResultSet rs = ps.getGeneratedKeys()) { rs.next(); return rs.getInt(1); }
        }
    }

    void delete(int id) throws SQLException {
        try (Connection c = Database.connect(); PreparedStatement ps = c.prepareStatement("DELETE FROM movies WHERE id = ?")) {
            ps.setInt(1, id);
            ps.executeUpdate();
        }
    }
}

class ShowDao {
    List<Show> all() throws SQLException {
        List<Show> list = new ArrayList<>();
        try (Connection c = Database.connect(); Statement st = c.createStatement();
             ResultSet rs = st.executeQuery("SELECT s.id, s.theatre, s.show_time, s.price, m.id, m.title, m.genre, m.duration "
                     + "FROM shows s JOIN movies m ON m.id = s.movie_id ORDER BY m.title, s.id")) {
            while (rs.next()) list.add(new Show(rs.getInt(1),
                    new Movie(rs.getInt(5), rs.getString(6), rs.getString(7), rs.getInt(8)),
                    rs.getString(2), rs.getString(3), rs.getDouble(4)));
        }
        return list;
    }

    void add(int movieId, String theatre, String time, double price) throws SQLException {
        try (Connection c = Database.connect(); PreparedStatement ps = c.prepareStatement(
                "INSERT INTO shows(movie_id, theatre, show_time, price) VALUES(?,?,?,?)")) {
            ps.setInt(1, movieId);
            ps.setString(2, theatre);
            ps.setString(3, time);
            ps.setDouble(4, price);
            ps.executeUpdate();
        }
    }
}

class BookingDao {
    private static final String SELECT =
            "SELECT b.id, u.full_name, m.title, s.show_time, "
          + "(SELECT GROUP_CONCAT(seat, ' ') FROM booking_seats WHERE booking_id = b.id), b.total, b.mode, b.created, s.theatre "
          + "FROM bookings b JOIN users u ON u.id = b.user_id JOIN shows s ON s.id = b.show_id "
          + "JOIN movies m ON m.id = s.movie_id ";

    Set<String> bookedSeats(int showId) throws SQLException {
        Set<String> seats = new HashSet<>();
        try (Connection c = Database.connect(); PreparedStatement ps = c.prepareStatement(
                "SELECT seat FROM booking_seats WHERE show_id = ?")) {
            ps.setInt(1, showId);
            try (ResultSet rs = ps.executeQuery()) { while (rs.next()) seats.add(rs.getString(1)); }
        }
        return seats;
    }

    /** Saves booking + seats in one transaction. A UNIQUE violation means a seat was already taken. */
    int create(int userId, int showId, List<String> seats, double total, String mode) throws SQLException {
        try (Connection c = Database.connect()) {
            c.setAutoCommit(false);
            try {
                int id;
                try (PreparedStatement ps = c.prepareStatement(
                        "INSERT INTO bookings(user_id, show_id, total, mode, created) VALUES(?,?,?,?,?)",
                        Statement.RETURN_GENERATED_KEYS)) {
                    ps.setInt(1, userId);
                    ps.setInt(2, showId);
                    ps.setDouble(3, total);
                    ps.setString(4, mode);
                    ps.setString(5, LocalDateTime.now().withNano(0).toString());
                    ps.executeUpdate();
                    try (ResultSet rs = ps.getGeneratedKeys()) { rs.next(); id = rs.getInt(1); }
                }
                try (PreparedStatement ps = c.prepareStatement(
                        "INSERT INTO booking_seats(booking_id, show_id, seat) VALUES(?,?,?)")) {
                    for (String seat : seats) {
                        ps.setInt(1, id);
                        ps.setInt(2, showId);
                        ps.setString(3, seat);
                        ps.executeUpdate();
                    }
                }
                c.commit();
                return id;
            } catch (SQLException e) {
                c.rollback();
                throw e;
            }
        }
    }

    List<Booking> forUser(int userId) throws SQLException { return query(SELECT + "WHERE b.user_id = ? ORDER BY b.id DESC", userId); }
    List<Booking> all() throws SQLException { return query(SELECT + "ORDER BY b.id DESC", null); }

    private List<Booking> query(String sql, Integer param) throws SQLException {
        List<Booking> list = new ArrayList<>();
        try (Connection c = Database.connect(); PreparedStatement ps = c.prepareStatement(sql)) {
            if (param != null) ps.setInt(1, param);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) list.add(new Booking(rs.getInt(1), rs.getString(2), rs.getString(3), rs.getString(4),
                        rs.getString(5), rs.getDouble(6), rs.getString(7), rs.getString(8), rs.getString(9)));
            }
        }
        return list;
    }

    boolean cancel(int bookingId, int userId) throws SQLException {
        try (Connection c = Database.connect(); PreparedStatement ps = c.prepareStatement(
                "DELETE FROM bookings WHERE id = ? AND user_id = ?")) {
            ps.setInt(1, bookingId);
            ps.setInt(2, userId);
            return ps.executeUpdate() > 0;                 // seats are freed by ON DELETE CASCADE
        }
    }

    double revenue() throws SQLException {
        try (Connection c = Database.connect(); Statement st = c.createStatement();
             ResultSet rs = st.executeQuery("SELECT COALESCE(SUM(total), 0) FROM bookings")) {
            return rs.next() ? rs.getDouble(1) : 0;
        }
    }
}
