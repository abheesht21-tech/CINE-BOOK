import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpServer;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.OutputStream;
import java.net.InetSocketAddress;
import java.net.URLDecoder;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.*;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.Executors;

/**
 * WEB PRESENTATION LAYER - replaces the JavaFX screens with modern dark-cinema HTML pages.
 * Uses the JDK's built-in HTTP server, so the only library needed is sqlite-jdbc.
 * Models, Payments, Dao and Services remain layered cleanly underneath.
 */
public class WebApp {
    static final AuthService auth = new AuthService();
    static final CinemaService cinema = new CinemaService();
    static final Map<String, User> sessions = new ConcurrentHashMap<>();   // session id -> logged in user
    static final boolean DEFAULT_ADMIN_PW = System.getenv("ADMIN_PASSWORD") == null;
    static final int ROWS = 5;
    static final int COLS = 8;
    static final int SEATS_PER_SHOW = ROWS * COLS;
    static final DateTimeFormatter DISPLAY_DT = DateTimeFormatter.ofPattern("dd MMM yyyy, hh:mm a", Locale.ENGLISH);

    interface Action { String run() throws Exception; }

    public static void main(String[] args) throws Exception {
        Database.init();
        int port = Integer.parseInt(System.getenv().getOrDefault("PORT", "8080"));
        HttpServer server = HttpServer.create(new InetSocketAddress(port), 0);
        server.createContext("/", WebApp::handle);
        server.setExecutor(Executors.newFixedThreadPool(8));
        server.start();
        System.out.println("CineBook web is running on port " + port);
    }

    // ================= ROUTER =================
    static void handle(HttpExchange ex) throws IOException {
        try {
            String method = ex.getRequestMethod();
            String route = method + " " + ex.getRequestURI().getPath();
            User u = currentUser(ex);
            Map<String, List<String>> q = params(ex.getRequestURI().getRawQuery());
            Map<String, List<String>> f = method.equals("POST")
                    ? params(new String(ex.getRequestBody().readAllBytes(), StandardCharsets.UTF_8)) : Map.of();

            switch (route) {
                case "GET /" -> redirect(ex, u == null ? "/login" : home(u), null);
                case "GET /login" -> send(ex, 200, page(null, "/login", flash(q) + loginForm(val(q, "m"), val(q, "t"))));
                case "POST /login" -> doLogin(ex, f);
                case "GET /register" -> send(ex, 200, page(null, "/register", flash(q) + registerForm(val(q, "m"), val(q, "t"))));
                case "POST /register" -> doRegister(ex, f);
                case "POST /logout" -> {
                    String sid = cookie(ex);
                    if (sid != null) sessions.remove(sid);
                    redirect(ex, "/login?t=ok&m=" + enc("You have been logged out."),
                            "sid=; Max-Age=0; Path=/; HttpOnly; SameSite=Lax");
                }
                default -> {
                    if (u == null) redirect(ex, "/login", null);
                    else secured(ex, route, u, q, f);
                }
            }
        } catch (Exception e) {
            e.printStackTrace();
            send(ex, 500, page(null, "", errorCard("Something went wrong",
                    "An unexpected server error occurred. Please try again.", "/", "Go home")));
        }
    }

    static final Set<String> ADMIN_ROUTES = Set.of("GET /admin", "POST /admin/addMovie", "POST /admin/deleteMovie",
            "POST /admin/addShow", "GET /reports");
    static final Set<String> CUSTOMER_ROUTES = Set.of("GET /movies", "GET /show", "POST /book", "GET /bookings", "POST /cancel");

    static void secured(HttpExchange ex, String route, User u, Map<String, List<String>> q, Map<String, List<String>> f) throws Exception {
        boolean admin = u.getRole() == Role.ADMIN;
        if (ADMIN_ROUTES.contains(route) && !admin) {
            send(ex, 403, page(u, "", errorCard("Admin access required",
                    "This section is protected for cinema administrators only.", "/movies", "Back to Movies")));
            return;
        }
        if (CUSTOMER_ROUTES.contains(route) && admin) {
            redirect(ex, "/admin", null);
            return;
        }

        switch (route) {
            // ----- customer -----
            case "GET /movies" -> send(ex, 200, page(u, "/movies", flash(q) + moviesPage()));
            case "GET /show" -> {
                Integer showId = parseIntOrNull(val(q, "id"));
                if (showId == null) {
                    send(ex, 400, page(u, "/movies", errorCard("Invalid show",
                            "Please choose a showtime from the movies list.", "/movies", "Browse Movies")));
                    return;
                }
                try {
                    Show s = cinema.showById(showId);
                    send(ex, 200, page(u, "/movies", flash(q) + showPage(s, cinema.bookedSeats(s.id()))));
                } catch (AppException e) {
                    send(ex, 404, page(u, "/movies", errorCard("Show not found",
                            e.getMessage(), "/movies", "Browse Movies")));
                }
            }
            case "POST /book" -> {
                Integer showId = parseIntOrNull(val(f, "showId"));
                if (showId == null) {
                    redirect(ex, "/movies?t=err&m=" + enc("Invalid show selected."), null);
                    return;
                }
                try {
                    Show s = cinema.showById(showId);
                    String mode = val(f, "mode");
                    String detail = val(f, "detail").trim();
                    if ("Card".equals(mode)) detail = detail.replaceAll("[\\s-]+", "");
                    int id = cinema.book(u, s, f.getOrDefault("seat", List.of()), mode, detail);
                    redirect(ex, "/ticket?id=" + id + "&new=1&t=ok&m="
                            + enc("Booking confirmed! Digital ticket " + bookingCode(id) + " is ready."), null);
                } catch (AppException e) {
                    redirect(ex, "/show?id=" + showId + "&t=err&m=" + enc(e.getMessage()), null);
                }
            }
            case "GET /bookings" -> send(ex, 200, page(u, "/bookings", flash(q) + bookingsPage(u)));
            case "POST /cancel" -> act(ex, "/bookings", () -> {
                cinema.cancel(Integer.parseInt(val(f, "id")), u.getId());
                return "Booking cancelled. Refund initiated.";
            });

            // ----- shared ticket / receipt -----
            case "GET /ticket" -> {
                Integer bid = parseIntOrNull(val(q, "id"));
                if (bid == null) {
                    send(ex, 400, page(u, admin ? "/reports" : "/bookings",
                            errorCard("Invalid ticket ID", "We could not locate that booking.",
                                    admin ? "/reports" : "/bookings", "View Bookings")));
                    return;
                }
                try {
                    Booking b = cinema.bookingById(bid, u);
                    boolean isNew = "1".equals(val(q, "new"));
                    send(ex, 200, page(u, admin ? "/reports" : "/bookings", flash(q) + ticketPage(b, u, isNew)));
                } catch (AppException e) {
                    send(ex, 404, page(u, admin ? "/reports" : "/bookings",
                            errorCard("Ticket not found", "This ticket does not exist or belongs to another account.",
                                    admin ? "/reports" : "/bookings", "Back to Bookings")));
                }
            }
            case "GET /ticket.pdf" -> {
                Integer bid = parseIntOrNull(val(q, "id"));
                if (bid == null) {
                    send(ex, 400, page(u, admin ? "/reports" : "/bookings",
                            errorCard("Invalid ticket ID", "We could not locate that booking.",
                                    admin ? "/reports" : "/bookings", "View Bookings")));
                    return;
                }
                try {
                    Booking booking = cinema.bookingById(bid, u);
                    sendPdf(ex, booking.id(), ticketPdf(booking));
                } catch (AppException e) {
                    send(ex, 404, page(u, admin ? "/reports" : "/bookings",
                            errorCard("Ticket not found", "This ticket does not exist or belongs to another account.",
                                    admin ? "/reports" : "/bookings", "Back to Bookings")));
                }
            }

            // ----- admin -----
            case "GET /admin" -> send(ex, 200, page(u, "/admin", flash(q) + adminPage()));
            case "POST /admin/addMovie" -> act(ex, "/admin", () -> {
                cinema.addMovie(val(f, "title"), val(f, "genre"), val(f, "duration"));
                return "Movie added to the catalog.";
            });
            case "POST /admin/deleteMovie" -> act(ex, "/admin", () -> {
                cinema.deleteMovie(movie(Integer.parseInt(val(f, "id"))));
                return "Movie and its scheduled shows were deleted.";
            });
            case "POST /admin/addShow" -> act(ex, "/admin", () -> {
                cinema.addShow(movie(Integer.parseInt(val(f, "movieId"))), val(f, "theatre"), val(f, "time"), val(f, "price"));
                return "New showtime added.";
            });
            case "GET /reports" -> send(ex, 200, page(u, "/reports", flash(q) + reportsPage()));

            default -> send(ex, 404, page(u, "", errorCard("Page not found",
                    "The page you requested doesn't exist.", home(u), "Go home")));
        }
    }

    // ================= ACTIONS =================
    static void doLogin(HttpExchange ex, Map<String, List<String>> f) throws IOException {
        try {
            User u = auth.login(val(f, "username"), val(f, "password"));
            String sid = UUID.randomUUID().toString();
            sessions.put(sid, u);
            redirect(ex, home(u), "sid=" + sid + "; Path=/; HttpOnly; SameSite=Lax");
        } catch (AuthException e) {
            send(ex, 401, page(null, "/login", flash(e.getMessage(), "err") + loginForm(e.getMessage(), "err")));
        }
    }

    static void doRegister(HttpExchange ex, Map<String, List<String>> f) throws IOException {
        try {
            auth.register(val(f, "name"), val(f, "username"), val(f, "password"));
            redirect(ex, "/login?t=ok&m=" + enc("Account created successfully. Please log in."), null);
        } catch (AuthException e) {
            send(ex, 400, page(null, "/register", flash(e.getMessage(), "err") + registerForm(e.getMessage(), "err")));
        }
    }

    static void act(HttpExchange ex, String back, Action a) throws IOException {
        String msg, type = "ok";
        try { msg = a.run(); }
        catch (AppException e) { msg = e.getMessage(); type = "err"; }
        catch (NumberFormatException e) { msg = "Please enter valid numbers."; type = "err"; }
        catch (Exception e) { e.printStackTrace(); msg = "Something went wrong."; type = "err"; }
        redirect(ex, back + "?t=" + type + "&m=" + enc(msg), null);
    }

    // ================= PAGES =================
    static String home(User u) { return u.getRole() == Role.ADMIN ? "/admin" : "/movies"; }

    static String loginForm(String alertMsg, String alertType) {
        String inline = (alertMsg != null && !alertMsg.isEmpty() && "err".equals(alertType))
                ? "<div class='inline-alert err' role='alert'><span>" + esc(alertMsg) + "</span></div>" : "";
        String demo = DEFAULT_ADMIN_PW
                ? "<div class='demo-box'><span>Demo admin: <code>admin</code> / <code>admin123</code></span>"
                + "<button type='button' class='link-btn' id='fill-demo-admin'>Auto-fill</button></div>"
                : "";
        return "<div class='auth-shell'><div class='auth-card'>"
                + "<div class='auth-logo'>" + brandMark()
                + "<div><div style='font-family:var(--display);font-weight:700;font-size:18px;letter-spacing:.05em'>"
                + "CINE<span class='brand-accent'>-BOOK</span></div>"
                + "<div class='muted' style='font-size:12px'>Premium Cinema Ticketing</div></div></div>"
                + "<h1>Welcome back</h1>"
                + "<p class='auth-sub'>Sign in to book seats, view digital tickets, or manage showtimes.</p>"
                + inline
                + "<form method='post' action='/login'>"
                + "<label class='field'>Username<input name='username' placeholder='Enter username' autocomplete='username' required></label>"
                + "<label class='field'>Password<div class='pw-wrap'>"
                + "<input type='password' name='password' placeholder='Enter password' autocomplete='current-password' required>"
                + pwToggleBtn() + "</div></label>"
                + "<button class='btn lg block' style='margin-top:16px'>Sign In</button></form>"
                + demo
                + "<div class='auth-foot'>New to CineBook? <a href='/register'>Create an account</a></div>"
                + "</div></div>";
    }

    static String registerForm(String alertMsg, String alertType) {
        String inline = (alertMsg != null && !alertMsg.isEmpty() && "err".equals(alertType))
                ? "<div class='inline-alert err' role='alert'><span>" + esc(alertMsg) + "</span></div>" : "";
        return "<div class='auth-shell'><div class='auth-card'>"
                + "<div class='auth-logo'>" + brandMark()
                + "<div><div style='font-family:var(--display);font-weight:700;font-size:18px;letter-spacing:.05em'>"
                + "CINE<span class='brand-accent'>-BOOK</span></div>"
                + "<div class='muted' style='font-size:12px'>Join the audience</div></div></div>"
                + "<h1>Create account</h1>"
                + "<p class='auth-sub'>Get instant seat selection, live GST receipts, and digital passes.</p>"
                + inline
                + "<form method='post' action='/register'>"
                + "<label class='field'>Full name<input name='name' placeholder='Your full name' autocomplete='name' required></label>"
                + "<label class='field'>Username<input name='username' placeholder='Choose a username' autocomplete='username' required></label>"
                + "<label class='field'>Password <span class='muted'>(6+ characters)</span><div class='pw-wrap'>"
                + "<input type='password' name='password' minlength='6' placeholder='Create a password' autocomplete='new-password' required>"
                + pwToggleBtn() + "</div></label>"
                + "<button class='btn lg block' style='margin-top:16px'>Create Account</button></form>"
                + "<div class='auth-foot'>Already have an account? <a href='/login'>Back to sign in</a></div>"
                + "</div></div>";
    }

    static String moviesPage() throws AppException {
        List<Movie> movies = cinema.movies();
        List<Show> allShows = cinema.allShows();
        Map<Integer, List<Show>> byMovie = new HashMap<>();
        Set<String> genres = new TreeSet<>(String.CASE_INSENSITIVE_ORDER);
        for (Movie m : movies) {
            if (m.genre() != null && !m.genre().isBlank()) genres.add(m.genre().trim());
        }
        for (Show s : allShows) {
            byMovie.computeIfAbsent(s.movie().id(), k -> new ArrayList<>()).add(s);
        }

        StringBuilder b = new StringBuilder();
        b.append("<section class='hero'><div>")
                .append("<div class='eyebrow'><span class='dot-live'></span> Now Showing</div>")
                .append("<h1>Experience Cinema in Comfort.</h1>")
                .append("<p>Pick a movie, select your ideal seats on our interactive hall map, and get an instant digital pass with GST breakdown.</p>")
                .append("<a class='btn alt sm' href='#mysuru-theatres'>Explore Mysuru theatres ↓</a>")
                .append("</div><div class='hero-stats'>")
                .append("<div class='hero-stat'><strong class='num'>").append(movies.size()).append("</strong><span>Movies</span></div>")
                .append("<div class='hero-stat'><strong class='num'>").append(allShows.size()).append("</strong><span>Shows</span></div>")
                .append("<div class='hero-stat'><strong class='num'>").append(SEATS_PER_SHOW).append("</strong><span>Seats / Hall</span></div>")
                .append("</div></section>");

        if (!movies.isEmpty()) {
            b.append("<div class='toolbar'><div class='search-box'>")
                    .append("<svg width='16' height='16' viewBox='0 0 24 24' fill='none' stroke='currentColor' stroke-width='2'>")
                    .append("<circle cx='11' cy='11' r='8'/><path d='m21 21-4.3-4.3'/></svg>")
                    .append("<input id='movie-search' type='search' placeholder='Search movies or genres...' aria-label='Search movies'></div>")
                    .append("<div class='pill-group'><button type='button' class='filter-pill active' data-genre='all'>All</button>");
            for (String g : genres) {
                b.append("<button type='button' class='filter-pill' data-genre='").append(esc(g.toLowerCase()))
                        .append("'>").append(esc(g)).append("</button>");
            }
            b.append("</div></div>");
        }

        b.append("<div class='movie-grid'>");
        for (Movie m : movies) {
            String genre = (m.genre() == null || m.genre().isBlank()) ? "Feature" : m.genre().trim();
            String gCls = genreClass(genre);
            String initial = m.title().isEmpty() ? "C" : m.title().substring(0, 1).toUpperCase(Locale.ENGLISH);
            String imageUrl = posterUrl(m);
            List<Show> shows = byMovie.getOrDefault(m.id(), List.of());

            b.append("<article class='movie-card' data-title='").append(esc(m.title()))
                    .append("' data-genre='").append(esc(genre)).append("'>")
                    .append("<div class='poster ").append(gCls).append("'>");
            if (!imageUrl.isBlank()) {
                b.append("<img class='poster-art' src='").append(esc(imageUrl)).append("' alt='' loading='lazy'>");
            }
            b.append("<div class='poster-top'><span class='badge gold'>").append(esc(genre)).append("</span>")
                    .append("<span class='badge num'>").append(formatDuration(m.duration())).append("</span></div>")
                    .append("<span class='poster-wm'>").append(esc(initial)).append("</span>")
                    .append("<div class='poster-monogram'>").append(esc(m.title())).append("</div></div>")
                    .append("<div class='movie-body'>")
                    .append("<div class='movie-meta'><span>").append(m.duration()).append(" min</span>")
                    .append("<span>•</span><span>").append(shows.size()).append(shows.size() == 1 ? " showtime" : " showtimes").append("</span>")
                    .append("<span>•</span><span>+18% GST</span></div>")
                    .append("<div class='showtimes-label'>Select a Showtime</div>");

            if (shows.isEmpty()) {
                b.append("<div class='chip-empty'>No shows scheduled yet.</div>");
            } else {
                b.append("<div class='showtime-list'>");
                for (Show s : shows) {
                    int booked = cinema.bookedSeats(s.id()).size();
                    int left = Math.max(0, SEATS_PER_SHOW - booked);
                    String availCls = left == 0 ? "sold" : (left <= 10 ? "low" : "");
                    String availText = left == 0 ? "Housefull" : left + " of " + SEATS_PER_SHOW + " seats left";
                    b.append("<a class='show-chip").append(left == 0 ? " soldout" : "")
                            .append("' href='/show?id=").append(s.id()).append("'>")
                            .append("<div><span class='st-theatre'>").append(esc(s.theatre())).append("</span>")
                            .append("<span class='st-time'>").append(esc(s.time())).append("</span>")
                            .append("<span class='st-avail ").append(availCls).append("'>").append(availText).append("</span></div>")
                            .append("<span class='st-price num'>").append(money(s.price())).append(" →</span></a>");
                }
                b.append("</div>");
            }
            b.append("</div></article>");
        }
        b.append("</div>");

        if (movies.isEmpty()) {
            b.append("<div class='card empty-state'><h3>No movies currently showing</h3>")
                    .append("<p>Check back soon for new releases.</p></div>");
        } else {
            b.append("<div class='card empty-state' id='movies-empty-filter' style='display:none'>")
                    .append("<h3>No matching movies</h3><p>Try clearing your search or choosing another genre.</p></div>");
        }
        b.append("<section class='theatre-section' id='mysuru-theatres'><div class='page-head'><div>")
                .append("<div class='eyebrow'>Find your screen</div><h2>Theatres in Mysuru</h2>")
                .append("<p>Browse the movies and sample showtimes listed at each cinema.</p></div></div>")
                .append("<div class='theatre-grid'>");
        for (String theatre : CinemaService.THEATRES) {
            b.append("<article class='card venue-card'><div class='venue-heading'>")
                    .append("<span class='venue-icon' aria-hidden='true'>").append(iconFilm()).append("</span>")
                    .append("<div><h3>").append(esc(theatre)).append("</h3><span class='muted'>Mysuru</span></div></div>")
                    .append("<ul class='venue-movies'>");
            boolean hasShows = false;
            for (Show show : allShows) {
                if (!show.theatre().equals(theatre)) continue;
                hasShows = true;
                b.append("<li><a href='/show?id=").append(show.id()).append("'><span>")
                        .append(esc(show.movie().title())).append("</span><small>")
                        .append(esc(show.time())).append(" · ").append(money(show.price())).append("</small></a></li>");
            }
            if (!hasShows) b.append("<li class='muted venue-empty'>No showtimes listed yet.</li>");
            b.append("</ul></article>");
        }
        b.append("</div></section>");
        return b.toString();
    }

    static String showPage(Show s, Set<String> taken) {
        int left = Math.max(0, SEATS_PER_SHOW - taken.size());
        int occPct = Math.min(100, (int) Math.round((taken.size() * 100.0) / SEATS_PER_SHOW));
        String genre = (s.movie().genre() == null || s.movie().genre().isBlank()) ? "Feature" : s.movie().genre();

        StringBuilder b = new StringBuilder();
        b.append("<a class='back-link' href='/movies'>← Back to Now Showing</a>")
                .append("<form method='post' action='/book' id='book-form'")
                .append(" data-price='").append(s.price()).append("'")
                .append(" data-gst-rate='").append(CinemaService.GST_RATE).append("'")
                .append(" data-movie='").append(esc(s.movie().title())).append("'")
                .append(" data-theatre='").append(esc(s.theatre())).append("'")
                .append(" data-time='").append(esc(s.time())).append("'>")
                .append("<input type='hidden' name='showId' value='").append(s.id()).append("'>")
                .append("<div class='booking-layout'>");

        // Left: Cinema Auditorium
        b.append("<section class='card theater-card'>")
                .append("<div class='theater-header'><div>")
                .append("<div class='eyebrow'>Select Your Seats</div>")
                .append("<h1>").append(esc(s.movie().title())).append("</h1>")
                .append("<div class='theater-meta'>")
                .append("<span class='badge gold'>").append(esc(genre)).append("</span>")
                .append("<span class='badge blue'>").append(esc(s.theatre())).append("</span>")
                .append("<span class='badge'>").append(esc(s.time())).append("</span>")
                .append("<span class='badge num'>").append(money(s.price())).append(" / seat</span>")
                .append("<span class='badge green num' id='avail-count'>").append(left).append(" of ").append(SEATS_PER_SHOW).append(" available</span>")
                .append("</div></div></div>");

        // Curved Screen Banner
        b.append("<div class='screen-stage'>")
                .append("<svg class='screen-svg' viewBox='0 0 560 46' preserveAspectRatio='none' aria-hidden='true'>")
                .append("<defs><linearGradient id='scrGrad' x1='0' y1='0' x2='1' y2='0'>")
                .append("<stop offset='0%' stop-color='rgba(245,185,66,0.12)'/>")
                .append("<stop offset='50%' stop-color='rgba(255,244,214,0.95)'/>")
                .append("<stop offset='100%' stop-color='rgba(245,185,66,0.12)'/>")
                .append("</linearGradient></defs>")
                .append("<path d='M 18 32 Q 280 -4 542 32' fill='none' stroke='url(#scrGrad)' stroke-width='5' stroke-linecap='round'/>")
                .append("<path d='M 32 38 Q 280 5 528 38' fill='none' stroke='rgba(229,9,20,0.28)' stroke-width='2' stroke-linecap='round'/>")
                .append("</svg>")
                .append("<div class='screen-glow'></div>")
                .append("<div class='screen-label'>SCREEN THIS WAY</div></div>");

        // Seat Grid with Row Labels + Center Aisle
        b.append("<div class='seat-scroll'><div class='seat-auditorium'>");
        b.append("<div class='seat-row'><span></span>");
        for (int c = 1; c <= COLS; c++) {
            b.append("<span class='seat-col-head'>").append(c).append("</span>");
            if (c == 4) b.append("<span class='aisle-gap'></span>");
        }
        b.append("<span></span></div>");

        for (int r = 0; r < ROWS; r++) {
            char rowChar = (char) ('A' + r);
            b.append("<div class='seat-row'><span class='row-label'>").append(rowChar).append("</span>");
            for (int c = 1; c <= COLS; c++) {
                String id = "" + rowChar + c;
                boolean booked = taken.contains(id);
                b.append("<label class='seat").append(booked ? " is-booked" : "").append("' aria-label='Seat ").append(id)
                        .append(booked ? " booked" : " available").append("'>")
                        .append("<input type='checkbox' name='seat' value='").append(id).append("'")
                        .append(booked ? " disabled" : "").append(">")
                        .append("<span class='seat-box'>").append(id).append("</span></label>");
                if (c == 4) b.append("<span class='aisle-gap'></span>");
            }
            b.append("<span class='row-label'>").append(rowChar).append("</span></div>");
        }
        b.append("</div></div>");

        // Legend & Occupancy Bar
        b.append("<div class='legend-row'>")
                .append("<span class='legend-item'><span class='legend-swatch avail'></span>Available</span>")
                .append("<span class='legend-item'><span class='legend-swatch sel'></span>Selected</span>")
                .append("<span class='legend-item'><span class='legend-swatch booked'></span>Booked</span>")
                .append("<span class='muted' style='font-size:12px'>Max 10 seats / booking</span>")
                .append("</div>")
                .append("<div class='occ-bar' title='Show occupancy: ").append(occPct).append("% booked'>")
                .append("<span style='width:").append(occPct).append("%'></span></div>")
                .append("</section>");

        // Right: Sticky Summary + Live GST Calculator
        b.append("<aside class='card summary-card'>")
                .append("<div class='card-head' style='margin-bottom:12px'><h2>Booking Summary</h2>")
                .append("<span class='badge gold num' id='seat-count'>0 / 10 selected</span></div>")
                .append("<div style='display:flex;justify-content:space-between;align-items:center;margin-bottom:6px'>")
                .append("<span class='muted' style='font-size:12px;font-weight:600;text-transform:uppercase;letter-spacing:.08em'>Selected Seats</span>")
                .append("<button type='button' class='link-btn' id='clear-seats' style='display:none'>Clear all</button></div>")
                .append("<div class='seat-chips' id='selected-chips'><span class='chip-empty'>Tap green seats on the map to begin</span></div>")
                .append("<div class='calc-box'>")
                .append("<div class='calc-row'><span>Base Tickets</span><strong class='num' id='calc-subtotal'>0 × ").append(money(s.price())).append(" (₹0)</strong></div>")
                .append("<div class='calc-row'><span>GST (18%)</span><strong class='num' id='calc-gst'>₹0</strong></div>")
                .append("<div class='calc-divider'></div>")
                .append("<div class='calc-total'><span>Total Payable</span><strong class='num' id='calc-total'>₹0</strong></div>")
                .append("</div>")
                .append("<input type='hidden' name='mode' id='mode' value='Card'>")
                .append("<div class='muted' style='font-size:12px;font-weight:600;text-transform:uppercase;letter-spacing:.08em'>Payment Method</div>")
                .append("<div class='pay-tabs'>")
                .append("<button type='button' class='pay-tab active' data-mode='Card'>")
                .append("<svg width='18' height='18' viewBox='0 0 24 24' fill='none' stroke='currentColor' stroke-width='2'><rect x='2' y='5' width='20' height='14' rx='2'/><path d='M2 10h20'/></svg>Card</button>")
                .append("<button type='button' class='pay-tab' data-mode='UPI'>")
                .append("<svg width='18' height='18' viewBox='0 0 24 24' fill='none' stroke='currentColor' stroke-width='2'><path d='M12 2 4 12l8 10 8-10Z'/></svg>UPI</button>")
                .append("<button type='button' class='pay-tab' data-mode='Cash'>")
                .append("<svg width='18' height='18' viewBox='0 0 24 24' fill='none' stroke='currentColor' stroke-width='2'><rect x='2' y='6' width='20' height='12' rx='2'/><circle cx='12' cy='12' r='2.5'/></svg>Cash</button>")
                .append("</div>")
                .append("<div id='detail-wrap'><label class='field'><span id='detail-label'>Card number (16 digits)</span>")
                .append("<input name='detail' id='detail' placeholder='1234 5678 9012 3456' autocomplete='off'></label></div>")
                .append("<div class='cash-note' id='cash-note'>No online payment needed. Pay securely at the cinema counter before showtime.</div>")
                .append("<button type='submit' class='btn lg block' id='pay-btn' style='margin-top:14px'>Select seats to continue</button>")
                .append("<p class='muted' style='font-size:11.5px;text-align:center;margin:10px 0 0'>Instant confirmation • E-ticket receipt generated</p>")
                .append("</aside></div></form>");
        return b.toString();
    }

    static String bookingsPage(User u) throws AppException {
        List<Booking> list = cinema.bookingsOf(u.getId());
        int totalSeats = 0;
        double spent = 0;
        for (Booking x : list) {
            totalSeats += sortedSeats(x.seats()).size();
            spent += x.total();
        }
        StringBuilder b = new StringBuilder();
        b.append("<div class='page-head'><div>")
                .append("<div class='eyebrow'>Your Passes</div>")
                .append("<h1>My Bookings</h1>")
                .append("<p>Open any booking to view, print, or download your digital cinema ticket.</p></div>")
                .append("<a class='btn' href='/movies'>+ Book New Tickets</a></div>");

        b.append("<div class='kpi-grid'>")
                .append(kpiCard("Active Bookings", String.valueOf(list.size()), "Total confirmed passes", "red", iconTicket()))
                .append(kpiCard("Tickets Booked", String.valueOf(totalSeats), "Across all upcoming shows", "blue", iconSeat()))
                .append(kpiCard("Total Spent", money(spent), "Inclusive of 18% GST", "gold", iconRupee()))
                .append("</div>");

        b.append(bookingTable(list, true, false));
        return b.toString();
    }

    static String ticketPage(Booking x, User u, boolean isNew) {
        String code = bookingCode(x.id());
        List<String> seats = sortedSeats(x.seats());
        double subtotal = CinemaService.subtotalFromTotal(x.total());
        double gst = CinemaService.gstFromTotal(x.total());
        String createdNice = formatCreated(x.created());
        String backHref = u.getRole() == Role.ADMIN ? "/reports" : "/bookings";
        String backLabel = u.getRole() == Role.ADMIN ? "← Back to Reports" : "← Back to My Bookings";

        StringBuilder seatChips = new StringBuilder();
        StringBuilder seatJson = new StringBuilder("[");
        for (int i = 0; i < seats.size(); i++) {
            String s = seats.get(i);
            seatChips.append("<span class='chip gold'>").append(esc(s)).append("</span>");
            if (i > 0) seatJson.append(",");
            seatJson.append("\"").append(escJson(s)).append("\"");
        }
        seatJson.append("]");

        String json = "{\"id\":" + x.id()
                + ",\"code\":\"" + escJson(code) + "\""
                + ",\"movie\":\"" + escJson(x.movie()) + "\""
                + ",\"theatre\":\"" + escJson(x.theatre()) + "\""
                + ",\"time\":\"" + escJson(x.time()) + "\""
                + ",\"customer\":\"" + escJson(x.customer()) + "\""
                + ",\"created\":\"" + escJson(createdNice) + "\""
                + ",\"mode\":\"" + escJson(x.mode()) + "\""
                + ",\"subtotal\":\"" + escJson(money(subtotal)) + "\""
                + ",\"gst\":\"" + escJson(money(gst)) + "\""
                + ",\"total\":\"" + escJson(money(x.total())) + "\""
                + ",\"seats\":" + seatJson + "}";

        StringBuilder b = new StringBuilder();
        b.append("<div class='ticket-page'>")
                .append("<a class='back-link' href='").append(backHref).append("'>").append(backLabel).append("</a>")
                .append("<div class='ticket-shell").append(isNew ? " just-booked" : "").append("'>")
                .append("<div class='ticket-main'>")
                .append("<div class='ticket-brand-row'>")
                .append("<div class='brand' style='margin:0'>").append(brandMark())
                .append("<span>CINE<span class='brand-accent'>-BOOK</span></span></div>")
                .append("<span class='badge green'>● CONFIRMED PASS</span></div>")
                .append("<div class='eyebrow' style='margin-bottom:4px'>Digital Ticket &amp; E-Receipt</div>")
                .append("<div class='ticket-title'>").append(esc(x.movie())).append("</div>")
                .append("<p class='muted' style='margin:0;font-size:13.5px'>Show this digital ticket at the cinema entrance for quick scan-in.</p>")
                .append("<div class='ticket-meta-grid'>")
                .append("<div class='tm-item'><label>Theatre</label><strong>").append(esc(x.theatre())).append("</strong></div>")
                .append("<div class='tm-item'><label>Showtime</label><strong>").append(esc(x.time())).append("</strong></div>")
                .append("<div class='tm-item'><label>Customer</label><strong>").append(esc(x.customer())).append("</strong></div>")
                .append("<div class='tm-item'><label>Booking ID</label><strong class='mono'>").append(esc(code)).append(" <span class='muted' style='font-size:12px'>(#").append(x.id()).append(")</span></strong></div>")
                .append("<div class='tm-item'><label>Booked On</label><strong>").append(esc(createdNice)).append("</strong></div>")
                .append("<div class='tm-item'><label>Paid Via</label><strong>").append(esc(x.mode())).append("</strong></div>")
                .append("</div>")
                .append("<div class='tm-item'><label>Seats (").append(seats.size()).append(")</label>")
                .append("<div class='seat-chips' style='min-height:auto;margin-top:6px'>").append(seatChips).append("</div></div>")
                .append("</div>");

        // Ticket Stub / Receipt
        b.append("<div class='ticket-stub'><div>")
                .append("<div class='muted' style='font-size:10.5px;font-weight:700;letter-spacing:.12em;text-transform:uppercase'>Booking Ref</div>")
                .append("<div class='stub-id'>").append(esc(code)).append("</div>")
                .append("<div class='receipt-lines' style='margin-top:18px'>")
                .append("<div class='muted' style='font-size:10.5px;font-weight:700;letter-spacing:.12em;text-transform:uppercase;margin-bottom:6px'>Payment Receipt</div>")
                .append("<div class='receipt-line'><span>Base Fare (").append(seats.size()).append(")</span><span class='num'>").append(money(subtotal)).append("</span></div>")
                .append("<div class='receipt-line'><span>GST (18%)</span><span class='num'>").append(money(gst)).append("</span></div>")
                .append("<div class='receipt-line total'><span>Total Paid</span><span class='num'>").append(money(x.total())).append("</span></div>")
                .append("<div style='margin-top:10px'><span class='badge ").append(modeBadgeClass(x.mode())).append("'>Paid via ").append(esc(x.mode())).append("</span></div>")
                .append("</div></div>")
                .append("<div class='barcode-box'><div class='barcode-bars'>").append(barcodeBars(x.id())).append("</div>")
                .append("<div class='barcode-code'>").append(esc(code)).append("</div></div>")
                .append("</div></div>");

        // Actions
        b.append("<div class='ticket-actions'>")
                .append("<button type='button' class='btn gold lg' id='print-ticket-btn'>")
                .append("<svg width='17' height='17' viewBox='0 0 24 24' fill='none' stroke='currentColor' stroke-width='2'><path d='M6 9V2h12v7'/><path d='M6 18H4a2 2 0 0 1-2-2v-5a2 2 0 0 1 2-2h16a2 2 0 0 1 2 2v5a2 2 0 0 1-2 2h-2'/><rect x='6' y='14' width='12' height='8'/></svg>")
                .append("Print / Save PDF</button>")
                .append("<button type='button' class='btn alt lg' id='download-ticket-btn'>")
                .append("<svg width='17' height='17' viewBox='0 0 24 24' fill='none' stroke='currentColor' stroke-width='2'><path d='M21 15v4a2 2 0 0 1-2 2H5a2 2 0 0 1-2-2v-4'/><polyline points='7 10 12 15 17 10'/><line x1='12' y1='15' x2='12' y2='3'/></svg>")
                .append("Download Ticket PNG</button>")
                .append("<a class='btn gold lg' href='/ticket.pdf?id=").append(x.id()).append("' download>")
                .append("<svg width='17' height='17' viewBox='0 0 24 24' fill='none' stroke='currentColor' stroke-width='2'><path d='M21 15v4a2 2 0 0 1-2 2H5a2 2 0 0 1-2-2v-4'/><polyline points='7 10 12 15 17 10'/><line x1='12' y1='15' x2='12' y2='3'/></svg>")
                .append("Download Ticket PDF</a>")
                .append(u.getRole() == Role.ADMIN
                        ? "<a class='btn alt lg' href='/reports'>All Bookings</a>"
                        : "<a class='btn alt lg' href='/movies'>Browse More Movies</a>")
                .append("</div>")
                .append("<script type='application/json' id='ticket-data'>").append(json).append("</script>")
                .append("</div>");
        return b.toString();
    }

    static byte[] ticketPdf(Booking booking) throws IOException {
        StringBuilder content = new StringBuilder();
        pdfRect(content, 0, 0, 612, 792, 0.95, 0.96, 0.98);
        pdfRect(content, 36, 82, 540, 628, 1, 1, 1);
        pdfRect(content, 418, 82, 158, 528, 0.98, 0.97, 0.94);
        pdfRect(content, 36, 610, 540, 100, 0.08, 0.09, 0.14);
        pdfRect(content, 36, 610, 7, 100, 0.90, 0.04, 0.10);

        pdfRect(content, 58, 650, 34, 34, 0.90, 0.04, 0.10);
        pdfText(content, "CB", 64, 661, 12, "F2", 1, 1, 1);
        pdfText(content, "CINE-BOOK", 104, 670, 17, "F2", 1, 1, 1);
        pdfText(content, "DIGITAL MOVIE PASS  /  MYSURU", 104, 652, 8, "F1", 0.78, 0.80, 0.86);
        pdfRect(content, 433, 653, 119, 27, 0.09, 0.26, 0.19);
        pdfText(content, "BOOKING CONFIRMED", 444, 663, 8, "F2", 0.49, 0.93, 0.68);

        pdfText(content, "MOVIE ADMISSION", 60, 584, 8, "F2", 0.78, 0.35, 0.15);
        pdfText(content, truncatePdfText(booking.movie(), 31), 60, 551, 23, "F2", 0.10, 0.11, 0.16);
        pdfText(content, "THEATRE", 60, 520, 8, "F2", 0.48, 0.51, 0.58);
        pdfText(content, truncatePdfText(booking.theatre(), 40), 60, 501, 12, "F2", 0.13, 0.15, 0.20);
        pdfText(content, "SHOWTIME", 60, 466, 8, "F2", 0.48, 0.51, 0.58);
        pdfText(content, truncatePdfText(booking.time(), 38), 60, 447, 12, "F2", 0.13, 0.15, 0.20);
        pdfText(content, "GUEST", 60, 412, 8, "F2", 0.48, 0.51, 0.58);
        pdfText(content, truncatePdfText(booking.customer(), 38), 60, 393, 12, "F2", 0.13, 0.15, 0.20);
        pdfText(content, "SEATS  (" + sortedSeats(booking.seats()).size() + ")", 60, 358, 8, "F2", 0.48, 0.51, 0.58);

        List<String> seats = sortedSeats(booking.seats());
        for (int i = 0; i < seats.size(); i++) {
            double x = 60 + (i % 5) * 46;
            double y = 329 - (i / 5) * 28;
            pdfRect(content, x, y, 38, 22, 1, 0.96, 0.87);
            pdfText(content, seats.get(i), x + 10, y + 7, 9, "F2", 0.57, 0.35, 0.03);
        }

        pdfLine(content, 60, 298, 395, 298, 0.84, 0.85, 0.88, true);
        double subtotal = CinemaService.subtotalFromTotal(booking.total());
        double gst = CinemaService.gstFromTotal(booking.total());
        pdfText(content, "Base fare", 60, 276, 10, "F1", 0.37, 0.39, 0.45);
        pdfText(content, pdfMoney(subtotal), 292, 276, 10, "F2", 0.15, 0.16, 0.20);
        pdfText(content, "GST  (18%)", 60, 253, 10, "F1", 0.37, 0.39, 0.45);
        pdfText(content, pdfMoney(gst), 292, 253, 10, "F2", 0.15, 0.16, 0.20);
        pdfLine(content, 60, 230, 395, 230, 0.84, 0.85, 0.88, false);
        pdfText(content, "TOTAL PAID", 60, 204, 9, "F2", 0.48, 0.51, 0.58);
        pdfText(content, pdfMoney(booking.total()), 60, 174, 21, "F2", 0.74, 0.42, 0.04);
        pdfText(content, "Inclusive of 18% GST", 60, 155, 8, "F1", 0.48, 0.51, 0.58);

        pdfLine(content, 416, 106, 416, 600, 0.77, 0.79, 0.83, true);
        pdfCircle(content, 416, 610, 12, 0.95, 0.96, 0.98);
        pdfCircle(content, 416, 126, 12, 0.95, 0.96, 0.98);
        pdfText(content, "YOUR PASS", 438, 580, 8, "F2", 0.48, 0.51, 0.58);
        pdfText(content, bookingCode(booking.id()), 438, 550, 16, "F2", 0.74, 0.42, 0.04);
        pdfText(content, "BOOKING ID", 438, 519, 7, "F2", 0.48, 0.51, 0.58);
        pdfText(content, "#" + booking.id(), 438, 502, 11, "F2", 0.13, 0.15, 0.20);
        pdfText(content, "PAYMENT", 438, 466, 7, "F2", 0.48, 0.51, 0.58);
        pdfText(content, truncatePdfText(booking.mode(), 18), 438, 448, 10, "F2", 0.13, 0.15, 0.20);
        pdfText(content, "BOOKED ON", 438, 413, 7, "F2", 0.48, 0.51, 0.58);
        pdfText(content, truncatePdfText(formatCreated(booking.created()), 21), 438, 395, 8, "F2", 0.13, 0.15, 0.20);
        pdfRect(content, 436, 270, 120, 80, 0.97, 0.97, 0.98);
        drawPdfBarcode(content, booking.id(), 445, 300);
        pdfText(content, bookingCode(booking.id()), 454, 280, 8, "F2", 0.13, 0.15, 0.20);
        pdfText(content, "BOOKING REFERENCE", 438, 254, 6, "F2", 0.48, 0.51, 0.58);

        pdfLine(content, 58, 126, 554, 126, 0.88, 0.89, 0.91, false);
        pdfText(content, "Please arrive 15 minutes before showtime.", 60, 104, 8, "F1", 0.40, 0.42, 0.47);
        pdfText(content, "CINE-BOOK  /  MYSURU", 427, 104, 8, "F2", 0.40, 0.42, 0.47);

        byte[] stream = content.toString().getBytes(StandardCharsets.US_ASCII);
        String[] objects = {
                "<< /Type /Catalog /Pages 2 0 R >>",
                "<< /Type /Pages /Kids [3 0 R] /Count 1 >>",
                "<< /Type /Page /Parent 2 0 R /MediaBox [0 0 612 792] /Resources << /Font << /F1 5 0 R /F2 6 0 R >> >> /Contents 4 0 R >>",
                "<< /Length " + stream.length + " >>\nstream\n" + content + "endstream",
                "<< /Type /Font /Subtype /Type1 /BaseFont /Helvetica >>",
                "<< /Type /Font /Subtype /Type1 /BaseFont /Helvetica-Bold >>"
        };
        ByteArrayOutputStream pdf = new ByteArrayOutputStream();
        pdf.write("%PDF-1.4\n".getBytes(StandardCharsets.US_ASCII));
        int[] offsets = new int[objects.length + 1];
        for (int i = 0; i < objects.length; i++) {
            offsets[i + 1] = pdf.size();
            pdf.write(((i + 1) + " 0 obj\n" + objects[i] + "\nendobj\n").getBytes(StandardCharsets.US_ASCII));
        }
        int xref = pdf.size();
        pdf.write(("xref\n0 " + offsets.length + "\n0000000000 65535 f \n").getBytes(StandardCharsets.US_ASCII));
        for (int i = 1; i < offsets.length; i++) {
            pdf.write(String.format(Locale.ROOT, "%010d 00000 n \n", offsets[i]).getBytes(StandardCharsets.US_ASCII));
        }
        pdf.write(("trailer\n<< /Size " + offsets.length + " /Root 1 0 R >>\nstartxref\n" + xref + "\n%%EOF\n")
                .getBytes(StandardCharsets.US_ASCII));
        return pdf.toByteArray();
    }

    static void pdfRect(StringBuilder content, double x, double y, double width, double height,
                        double red, double green, double blue) {
        content.append(pdfNum(red)).append(' ').append(pdfNum(green)).append(' ').append(pdfNum(blue))
                .append(" rg\n").append(pdfNum(x)).append(' ').append(pdfNum(y)).append(' ')
                .append(pdfNum(width)).append(' ').append(pdfNum(height)).append(" re f\n");
    }

    static void pdfLine(StringBuilder content, double x1, double y1, double x2, double y2,
                        double red, double green, double blue, boolean dashed) {
        content.append(pdfNum(red)).append(' ').append(pdfNum(green)).append(' ').append(pdfNum(blue)).append(" RG\n")
                .append(dashed ? "[3 4] 0 d\n" : "[] 0 d\n")
                .append(pdfNum(x1)).append(' ').append(pdfNum(y1)).append(" m ")
                .append(pdfNum(x2)).append(' ').append(pdfNum(y2)).append(" l S\n[] 0 d\n");
    }

    static void pdfCircle(StringBuilder content, double cx, double cy, double radius,
                          double red, double green, double blue) {
        double k = radius * 0.55228475;
        content.append(pdfNum(red)).append(' ').append(pdfNum(green)).append(' ').append(pdfNum(blue)).append(" rg\n")
                .append(pdfNum(cx + radius)).append(' ').append(pdfNum(cy)).append(" m ")
                .append(pdfNum(cx + radius)).append(' ').append(pdfNum(cy + k)).append(' ')
                .append(pdfNum(cx + k)).append(' ').append(pdfNum(cy + radius)).append(' ')
                .append(pdfNum(cx)).append(' ').append(pdfNum(cy + radius)).append(" c ")
                .append(pdfNum(cx - k)).append(' ').append(pdfNum(cy + radius)).append(' ')
                .append(pdfNum(cx - radius)).append(' ').append(pdfNum(cy + k)).append(' ')
                .append(pdfNum(cx - radius)).append(' ').append(pdfNum(cy)).append(" c ")
                .append(pdfNum(cx - radius)).append(' ').append(pdfNum(cy - k)).append(' ')
                .append(pdfNum(cx - k)).append(' ').append(pdfNum(cy - radius)).append(' ')
                .append(pdfNum(cx)).append(' ').append(pdfNum(cy - radius)).append(" c ")
                .append(pdfNum(cx + k)).append(' ').append(pdfNum(cy - radius)).append(' ')
                .append(pdfNum(cx + radius)).append(' ').append(pdfNum(cy - k)).append(' ')
                .append(pdfNum(cx + radius)).append(' ').append(pdfNum(cy)).append(" c f\n");
    }

    static void pdfText(StringBuilder content, String text, double x, double y, int size, String font,
                        double red, double green, double blue) {
        content.append(pdfNum(red)).append(' ').append(pdfNum(green)).append(' ').append(pdfNum(blue)).append(" rg\nBT /")
                .append(font).append(' ').append(size).append(" Tf ").append(pdfNum(x)).append(' ')
                .append(pdfNum(y)).append(" Td (").append(pdfEscape(text)).append(") Tj ET\n");
    }

    static void drawPdfBarcode(StringBuilder content, int seed, double x, double y) {
        double cursor = x;
        for (int i = 0; i < 32; i++) {
            int width = ((seed * 17 + i * 31) % 2) + 1;
            if (i % 2 == 0 || (seed + i) % 5 == 0) {
                pdfRect(content, cursor, y, width, 32, 0.08, 0.09, 0.11);
            }
            cursor += width + 1;
        }
    }

    static String pdfMoney(double amount) {
        return money(amount).replace("₹", "INR ");
    }

    static String pdfEscape(String value) {
        String ascii = (value == null ? "" : value)
                .replace("₹", "INR ")
                .replace("•", "-")
                .replace("→", ">");
        return ascii.replaceAll("[^\\x20-\\x7E]", "?")
                .replace("\\", "\\\\").replace("(", "\\(").replace(")", "\\)");
    }

    static String truncatePdfText(String value, int maxLength) {
        String safe = value == null ? "" : value;
        return safe.length() <= maxLength ? safe : safe.substring(0, maxLength - 1) + "...";
    }

    static String pdfNum(double value) {
        return String.format(Locale.ROOT, "%.2f", value);
    }

    static String adminPage() throws AppException {
        List<Movie> movies = cinema.movies();
        List<Show> shows = cinema.allShows();
        List<Booking> bookings = cinema.allBookings();
        Map<Integer, List<Show>> showsByMovie = new HashMap<>();
        for (Show s : shows) showsByMovie.computeIfAbsent(s.movie().id(), k -> new ArrayList<>()).add(s);

        StringBuilder b = new StringBuilder();
        b.append("<div class='page-head'><div>")
                .append("<div class='eyebrow'><span class='dot-live'></span> Admin Console</div>")
                .append("<h1>Dashboard &amp; Management</h1>")
                .append("<p>Monitor box-office revenue, bookings, and manage movies and showtimes.</p></div>")
                .append("<a class='btn alt' href='/reports'>Open Full Reports →</a></div>");

        b.append(analyticsKpis(movies, shows, bookings));
        b.append(revenueSplitCard(bookings));

        // Add Movie & Add Show side by side
        b.append("<div class='split-grid'>")
                .append("<section class='card'><div class='card-head'><h2>Add Movie</h2><span class='badge blue'>Catalog</span></div>")
                .append("<form method='post' action='/admin/addMovie'><div class='form-grid'>")
                .append("<label class='field'>Title<input name='title' placeholder='e.g. Dune: Part Two' required></label>")
                .append("<label class='field'>Genre<input name='genre' placeholder='e.g. Sci-Fi'></label>")
                .append("<label class='field'>Duration (min)<input name='duration' type='number' min='1' max='600' placeholder='166' required></label>")
                .append("</div><button class='btn' style='margin-top:12px'>+ Add Movie</button></form></section>");

        b.append("<section class='card'><div class='card-head'><h2>Add Showtime</h2><span class='badge gold'>Schedule</span></div>")
                .append("<form method='post' action='/admin/addShow'><div class='form-grid'>")
                .append("<label class='field'>Movie<select name='movieId'").append(movies.isEmpty() ? " disabled" : "").append(">");
        for (Movie m : movies) {
            b.append("<option value='").append(m.id()).append("'>").append(esc(m.title())).append("</option>");
        }
        b.append("</select></label>")
                .append("<label class='field'>Theatre<select name='theatre'>");
        for (String theatre : CinemaService.THEATRES) {
            b.append("<option>").append(esc(theatre)).append("</option>");
        }
        b.append("</select></label>")
                .append("<label class='field'>Show time<input name='time' placeholder='Sat 7:30 PM' required></label>")
                .append("<label class='field'>Base Price (₹)<input name='price' type='number' step='1' min='1' placeholder='250' required></label>")
                .append("</div><button class='btn gold' style='margin-top:12px'").append(movies.isEmpty() ? " disabled" : "").append(">+ Add Showtime</button></form></section></div>");

        // Movie catalog with embedded showtimes
        b.append("<section class='card'><div class='card-head'><h2>Movies &amp; Scheduled Shows</h2>")
                .append("<span class='badge num'>").append(movies.size()).append(" movies • ").append(shows.size()).append(" shows</span></div>");
        if (movies.isEmpty()) {
            b.append("<div class='empty-state'><h3>No movies yet</h3><p>Add your first movie above to get started.</p></div>");
        } else {
            b.append("<div class='table-wrap'><table><thead><tr><th>Movie</th><th>Genre</th><th>Duration</th><th>Theatre Showtimes</th><th>Action</th></tr></thead><tbody>");
            for (Movie m : movies) {
                List<Show> ms = showsByMovie.getOrDefault(m.id(), List.of());
                b.append("<tr><td><strong class='primary'>").append(esc(m.title())).append("</strong></td>")
                        .append("<td><span class='badge'>").append(esc((m.genre() == null || m.genre().isBlank()) ? "—" : m.genre())).append("</span></td>")
                        .append("<td class='num'>").append(m.duration()).append(" min</td><td><div class='mini-shows'>");
                if (ms.isEmpty()) {
                    b.append("<span class='muted' style='font-size:12px'>No shows</span>");
                } else {
                    for (Show s : ms) {
                        int sold = cinema.bookedSeats(s.id()).size();
                        b.append("<span class='mini-show'>").append(esc(s.theatre())).append(" · ").append(esc(s.time()))
                                .append(" <b>").append(money(s.price())).append("</b>")
                                .append("<span class='muted'>(").append(sold).append("/").append(SEATS_PER_SHOW).append(")</span></span>");
                    }
                }
                b.append("</div></td><td><form method='post' action='/admin/deleteMovie'")
                        .append(" data-confirm-title='Delete movie?'")
                        .append(" data-confirm='Delete &quot;").append(esc(m.title())).append("&quot; along with all its scheduled shows and bookings? This cannot be undone.'")
                        .append(" data-confirm-btn='Delete Movie' data-confirm-danger='1'>")
                        .append("<input type='hidden' name='id' value='").append(m.id()).append("'>")
                        .append("<button type='submit' class='btn danger sm'>Delete</button></form></td></tr>");
            }
            b.append("</tbody></table></div>");
        }
        b.append("</section>");

        // Recent Bookings preview
        List<Booking> recent = bookings.size() > 6 ? bookings.subList(0, 6) : bookings;
        b.append("<section class='card'><div class='card-head'><h2>Recent Bookings</h2>")
                .append("<a class='link-btn' href='/reports'>View all (").append(bookings.size()).append(") →</a></div>")
                .append(bookingTableRows(recent, false, true))
                .append("</section>");
        return b.toString();
    }

    static String reportsPage() throws AppException {
        List<Movie> movies = cinema.movies();
        List<Show> shows = cinema.allShows();
        List<Booking> bookings = cinema.allBookings();

        StringBuilder b = new StringBuilder();
        b.append("<div class='page-head'><div>")
                .append("<div class='eyebrow'>Box-Office Analytics</div>")
                .append("<h1>Revenue &amp; Bookings Report</h1>")
                .append("<p>Complete transaction ledger with GST breakdown, payment split, and CSV export.</p></div>")
                .append("<button type='button' class='btn gold' id='export-csv-btn'>")
                .append("<svg width='16' height='16' viewBox='0 0 24 24' fill='none' stroke='currentColor' stroke-width='2'><path d='M21 15v4a2 2 0 0 1-2 2H5a2 2 0 0 1-2-2v-4'/><polyline points='7 10 12 15 17 10'/><line x1='12' y1='15' x2='12' y2='3'/></svg>")
                .append("Export CSV</button></div>");

        b.append(analyticsKpis(movies, shows, bookings));
        b.append(revenueSplitCard(bookings));

        b.append("<section class='card'><div class='card-head'><h2>All Bookings</h2>")
                .append("<div style='display:flex;gap:10px;flex-wrap:wrap;align-items:center'>")
                .append("<div class='search-box' style='min-width:200px;max-width:260px'>")
                .append("<svg width='15' height='15' viewBox='0 0 24 24' fill='none' stroke='currentColor' stroke-width='2'><circle cx='11' cy='11' r='8'/><path d='m21 21-4.3-4.3'/></svg>")
                .append("<input id='report-search' type='search' placeholder='Search ID, customer, movie...'></div>")
                .append("<select id='report-mode' style='width:auto;margin:0;padding:9px 12px;border-radius:999px'>")
                .append("<option value='all'>All payments</option><option value='Card'>Card</option>")
                .append("<option value='UPI'>UPI</option><option value='Cash'>Cash</option></select>")
                .append("</div></div>")
                .append(bookingTable(bookings, false, true))
                .append("</section>");
        return b.toString();
    }

    static String analyticsKpis(List<Movie> movies, List<Show> shows, List<Booking> bookings) throws AppException {
        double totalRev = cinema.revenue();
        double totalGst = 0;
        int seatsSold = 0;
        for (Booking x : bookings) {
            seatsSold += sortedSeats(x.seats()).size();
            totalGst += CinemaService.gstFromTotal(x.total());
        }
        int totalCap = shows.size() * SEATS_PER_SHOW;
        int occ = totalCap == 0 ? 0 : (int) Math.round((seatsSold * 100.0) / totalCap);
        double avg = bookings.isEmpty() ? 0 : totalRev / bookings.size();

        return "<div class='kpi-grid'>"
                + kpiCard("Total Revenue", money(totalRev), "Incl. " + money(totalGst) + " GST (18%)", "gold", iconRupee())
                + kpiCard("Total Bookings", String.valueOf(bookings.size()), "Avg. " + money(avg) + " / order", "red", iconTicket())
                + kpiCard("Seats Sold", String.valueOf(seatsSold), occ + "% overall occupancy", "green", iconSeat())
                + kpiCard("Movies & Shows", movies.size() + " / " + shows.size(), "Active catalog & schedule", "blue", iconFilm())
                + "</div>";
    }

    static String revenueSplitCard(List<Booking> bookings) {
        double card = 0, upi = 0, cash = 0, base = 0, gst = 0, total = 0;
        int cCount = 0, uCount = 0, csCount = 0;
        for (Booking x : bookings) {
            total += x.total();
            base += CinemaService.subtotalFromTotal(x.total());
            gst += CinemaService.gstFromTotal(x.total());
            if ("Card".equalsIgnoreCase(x.mode())) { card += x.total(); cCount++; }
            else if ("UPI".equalsIgnoreCase(x.mode())) { upi += x.total(); uCount++; }
            else { cash += x.total(); csCount++; }
        }
        int cPct = total == 0 ? 0 : (int) Math.round(card * 100 / total);
        int uPct = total == 0 ? 0 : (int) Math.round(upi * 100 / total);
        int csPct = total == 0 ? 0 : Math.round(cash * 100 / total) > 100 ? 100 : (int) Math.round(cash * 100 / total);

        return "<div class='split-grid'>"
                + "<section class='card'><div class='card-head'><h3>Payment Mode Breakdown</h3>"
                + "<span class='badge num'>" + bookings.size() + " txns</span></div>"
                + barItem("Card (" + cCount + ")", money(card) + " • " + cPct + "%", cPct, "card-fill")
                + barItem("UPI (" + uCount + ")", money(upi) + " • " + uPct + "%", uPct, "upi-fill")
                + barItem("Cash (" + csCount + ")", money(cash) + " • " + csPct + "%", csPct, "cash-fill")
                + "</section>"
                + "<section class='card'><div class='card-head'><h3>Tax &amp; Revenue Summary</h3>"
                + "<span class='badge gold'>18% GST</span></div>"
                + "<div class='calc-box' style='margin:0'>"
                + "<div class='calc-row'><span>Base Ticket Revenue</span><strong class='num'>" + money(base) + "</strong></div>"
                + "<div class='calc-row'><span>Total GST Collected</span><strong class='num'>" + money(gst) + "</strong></div>"
                + "<div class='calc-divider'></div>"
                + "<div class='calc-total'><span>Gross Revenue</span><strong class='num'>" + money(total) + "</strong></div>"
                + "</div></section></div>";
    }

    static String barItem(String label, String meta, int pct, String cls) {
        return "<div class='bar-item'><div class='bar-meta'><span>" + esc(label)
                + "</span><strong class='num'>" + esc(meta) + "</strong></div>"
                + "<div class='bar-track'><div class='bar-fill " + cls + "' style='width:" + pct + "%'></div></div></div>";
    }

    static String bookingTable(List<Booking> list, boolean customerView, boolean isReportTable) {
        String idAttr = isReportTable ? " id='reports-table'" : "";
        StringBuilder b = new StringBuilder();
        if (!isReportTable) b.append("<div class='card'>");
        if (list.isEmpty()) {
            b.append("<div class='empty-state'><h3>No bookings yet</h3><p>")
                    .append(customerView ? "Pick a movie and reserve your first seats!" : "Completed customer bookings will appear here.")
                    .append("</p>")
                    .append(customerView ? "<a class='btn' style='margin-top:8px' href='/movies'>Browse Movies</a>" : "")
                    .append("</div>");
        } else {
            b.append("<div class='table-wrap'><table").append(idAttr).append("><thead><tr><th>Booking ID</th>");
            if (!customerView) b.append("<th>Customer</th>");
            b.append("<th>Movie</th><th>Theatre</th><th>Showtime</th><th>Seats</th><th>Total (incl. GST)</th><th>Payment</th><th>Actions</th></tr></thead><tbody>");
            for (Booking x : list) {
                b.append("<tr").append(isReportTable ? " data-report-row='1' data-mode='" + esc(x.mode()) + "'" : "").append(">")
                        .append("<td class='mono'><strong class='primary'>").append(esc(bookingCode(x.id()))).append("</strong></td>");
                if (!customerView) b.append("<td>").append(esc(x.customer())).append("</td>");
                b.append("<td><strong class='primary'>").append(esc(x.movie())).append("</strong></td>")
                        .append("<td>").append(esc(x.theatre())).append("</td>")
                        .append("<td>").append(esc(x.time())).append("</td>")
                        .append("<td><div class='mini-shows'>");
                for (String seat : sortedSeats(x.seats())) {
                    b.append("<span class='chip gold' style='padding:2px 7px;font-size:11px'>").append(esc(seat)).append("</span>");
                }
                b.append("</div></td><td class='num'><strong style='color:var(--gold)'>").append(money(x.total())).append("</strong></td>")
                        .append("<td><span class='badge ").append(modeBadgeClass(x.mode())).append("'>").append(esc(x.mode())).append("</span></td>")
                        .append("<td><div class='actions-cell'>")
                        .append("<a class='btn alt sm' href='/ticket?id=").append(x.id()).append("'>Ticket</a>")
                        .append("<a class='btn alt sm' href='/ticket.pdf?id=").append(x.id()).append("' download>PDF</a>");
                if (customerView) {
                    b.append("<form method='post' action='/cancel' style='margin:0'")
                            .append(" data-confirm-title='Cancel booking?'")
                            .append(" data-confirm='Cancel booking ").append(esc(bookingCode(x.id()))).append(" for ")
                            .append(esc(x.movie())).append("? Your seats will be released and a refund initiated.'")
                            .append(" data-confirm-btn='Cancel Booking' data-confirm-danger='1'>")
                            .append("<input type='hidden' name='id' value='").append(x.id()).append("'>")
                            .append("<button type='submit' class='btn danger sm'>Cancel</button></form>");
                }
                b.append("</div></td></tr>");
            }
            if (isReportTable) {
                b.append("<tr id='report-empty-filter' style='display:none'><td colspan='9' style='text-align:center;color:var(--muted);padding:24px'>No bookings match your filters.</td></tr>");
            }
            b.append("</tbody></table></div>");
        }
        if (!isReportTable) b.append("</div>");
        return b.toString();
    }

    static String bookingTableRows(List<Booking> list, boolean customerView, boolean compact) {
        return bookingTable(list, customerView, false).replaceFirst("^<div class='card'>", "").replaceFirst("</div>$", "");
    }

    static String errorCard(String title, String message, String href, String btnText) {
        return "<div class='card empty-state' style='max-width:520px;margin:40px auto'>"
                + "<h2>" + esc(title) + "</h2>"
                + "<p style='margin:10px 0 18px'>" + esc(message) + "</p>"
                + "<a class='btn' href='" + esc(href) + "'>" + esc(btnText) + "</a></div>";
    }

    static String kpiCard(String label, String value, String sub, String color, String svgIcon) {
        return "<div class='kpi-card'><div class='kpi-top'><span class='kpi-label'>" + esc(label)
                + "</span><span class='kpi-icon " + color + "'>" + svgIcon + "</span></div>"
                + "<div class='kpi-value num'>" + esc(value) + "</div>"
                + "<div class='kpi-sub'>" + esc(sub) + "</div></div>";
    }

    // ================= SHELL =================
    static String page(User u, String activePath, String body) {
        String nav = "";
        if (u != null) {
            boolean admin = u.getRole() == Role.ADMIN;
            String links = admin
                    ? navLink("/admin", "Dashboard", activePath) + navLink("/reports", "Reports", activePath)
                    : navLink("/movies", "Movies", activePath) + navLink("/bookings", "My Bookings", activePath);
            String initial = u.getFullName().isEmpty() ? "U" : u.getFullName().substring(0, 1).toUpperCase(Locale.ENGLISH);
            nav = "<div class='nav-links'>" + links + "</div>"
                    + "<div class='nav-user'>"
                    + "<span class='user-pill'><span class='avatar'>" + esc(initial) + "</span>"
                    + "<span class='uname'>" + esc(u.getFullName()) + "</span>"
                    + "<span class='role-tag" + (admin ? " admin" : "") + "'>" + u.getRole() + "</span></span>"
                    + "<form method='post' action='/logout'><button class='btn alt sm'>Logout</button></form></div>";
        }
        String brandHref = u == null ? "/login" : home(u);
        StringBuilder html = new StringBuilder(32_768);
        html.append("<!DOCTYPE html><html lang='en'><head><meta charset='utf-8'>")
                .append("<meta name='viewport' content='width=device-width, initial-scale=1'>")
                .append("<title>CINE-BOOK — Cinema Ticket Booking</title>")
                .append("<link rel='preconnect' href='https://fonts.googleapis.com'>")
                .append("<link rel='preconnect' href='https://fonts.gstatic.com' crossorigin>")
                .append("<link href='https://fonts.googleapis.com/css2?family=JetBrains+Mono:wght@500;700&family=Plus+Jakarta+Sans:wght@400;500;600;700&family=Space+Grotesk:wght@600;700&display=swap' rel='stylesheet'>")
                .append("<style>").append(WebAssets.CSS).append("</style></head><body>")
                .append("<header class='nav-wrap'><nav class='topbar'>")
                .append("<a class='brand' href='").append(brandHref).append("'>").append(brandMark())
                .append("<span>CINE<span class='brand-accent'>-BOOK</span></span></a>")
                .append(nav).append("</nav></header>")
                .append("<main class='container'>").append(body).append("</main>")
                .append("<footer class='site-foot'>CINE-BOOK • Interactive Cinema Ticketing &amp; Instant E-Receipts</footer>")
                .append("<script>").append(WebAssets.JS).append("</script></body></html>");
        return html.toString();
    }

    static String navLink(String href, String label, String activePath) {
        return "<a class='nav-link" + (href.equals(activePath) ? " active" : "") + "' href='" + href + "'>" + esc(label) + "</a>";
    }

    static String brandMark() {
        return "<span class='brand-mark' aria-hidden='true'>"
                + "<svg width='18' height='18' viewBox='0 0 24 24' fill='none' stroke='#fff' stroke-width='2.2' stroke-linecap='round' stroke-linejoin='round'>"
                + "<path d='M2 9a3 3 0 0 1 0 6v2a2 2 0 0 0 2 2h16a2 2 0 0 0 2-2v-2a3 3 0 0 1 0-6V7a2 2 0 0 0-2-2H4a2 2 0 0 0-2 2Z'/>"
                + "<path d='M13 5v2'/><path d='M13 17v2'/><path d='M13 11v2'/></svg></span>";
    }

    static String pwToggleBtn() {
        return "<button type='button' class='pw-toggle' aria-label='Show password'>"
                + "<svg width='18' height='18' viewBox='0 0 24 24' fill='none' stroke='currentColor' stroke-width='2'>"
                + "<path d='M2 12s3-7 10-7 10 7 10 7-3 7-10 7-10-7-10-7Z'/><circle cx='12' cy='12' r='3'/></svg></button>";
    }

    static String iconRupee() {
        return "<svg width='18' height='18' viewBox='0 0 24 24' fill='none' stroke='currentColor' stroke-width='2'><path d='M6 3h12'/><path d='M6 8h12'/><path d='m6 13 8.5 8'/><path d='M6 13h3a4 4 0 0 0 0-8'/></svg>";
    }
    static String iconTicket() {
        return "<svg width='18' height='18' viewBox='0 0 24 24' fill='none' stroke='currentColor' stroke-width='2'><path d='M2 9a3 3 0 0 1 0 6v2a2 2 0 0 0 2 2h16a2 2 0 0 0 2-2v-2a3 3 0 0 1 0-6V7a2 2 0 0 0-2-2H4a2 2 0 0 0-2 2Z'/></svg>";
    }
    static String iconSeat() {
        return "<svg width='18' height='18' viewBox='0 0 24 24' fill='none' stroke='currentColor' stroke-width='2'><path d='M5 13V7a2 2 0 0 1 2-2h10a2 2 0 0 1 2 2v6'/><path d='M3 15h18v4H3z'/></svg>";
    }
    static String iconFilm() {
        return "<svg width='18' height='18' viewBox='0 0 24 24' fill='none' stroke='currentColor' stroke-width='2'><rect x='2' y='2' width='20' height='20' rx='2'/><path d='M7 2v20M17 2v20M2 12h20'/></svg>";
    }

    // ================= HELPERS =================
    static Movie movie(int id) throws AppException {
        for (Movie m : cinema.movies()) if (m.id() == id) return m;
        throw new AppException("Movie not found.");
    }

    static String posterUrl(Movie movie) {
        return switch (movie.title().toLowerCase(Locale.ROOT)) {
            case "interstellar" -> "https://image.tmdb.org/t/p/w500/gEU2QniE6E77NI6lCU6MxlNBvIx.jpg";
            case "3 idiots" -> "https://image.tmdb.org/t/p/w500/66A9MqXOyVFCssoloscw79z8Tew.jpg";
            case "dune: part two" -> "https://image.tmdb.org/t/p/w500/1pdfLvkbY9ohJlCjQH2CZjjYVvJ.jpg";
            case "spider-man: no way home" -> "https://image.tmdb.org/t/p/w500/1g0dhYtq4irTY1GPXvft6k4YLjm.jpg";
            default -> "";
        };
    }

    static User currentUser(HttpExchange ex) {
        String sid = cookie(ex);
        return sid == null ? null : sessions.get(sid);
    }

    static String cookie(HttpExchange ex) {
        String header = ex.getRequestHeaders().getFirst("Cookie");
        if (header == null) return null;
        for (String part : header.split(";")) {
            String p = part.trim();
            if (p.startsWith("sid=")) return p.substring(4);
        }
        return null;
    }

    static String flash(Map<String, List<String>> q) { return flash(val(q, "m"), val(q, "t")); }

    static String flash(String msg, String type) {
        if (msg == null || msg.isEmpty()) return "";
        String t = "err".equals(type) ? "err" : ("warn".equals(type) ? "warn" : "ok");
        return "<div id='cb-flash-data' data-type='" + t + "' data-msg='" + esc(msg) + "' hidden></div>";
    }

    static String bookingCode(int id) { return String.format(Locale.ENGLISH, "CB-%04d", id); }

    static String money(double amount) {
        double rounded = CinemaService.round2(amount);
        long whole = Math.round(rounded);
        String digits;
        if (Math.abs(rounded - whole) < 0.001) {
            digits = formatIndianInt(whole);
        } else {
            String s = String.format(Locale.ENGLISH, "%.2f", rounded);
            int dot = s.indexOf('.');
            digits = formatIndianInt(Long.parseLong(s.substring(0, dot))) + s.substring(dot);
        }
        return "₹" + digits;
    }

    static String formatIndianInt(long n) {
        boolean neg = n < 0;
        String s = Long.toString(Math.abs(n));
        if (s.length() <= 3) return (neg ? "-" : "") + s;
        String last3 = s.substring(s.length() - 3);
        String rest = s.substring(0, s.length() - 3);
        StringBuilder out = new StringBuilder();
        while (rest.length() > 2) {
            out.insert(0, "," + rest.substring(rest.length() - 2));
            rest = rest.substring(0, rest.length() - 2);
        }
        return (neg ? "-" : "") + rest + out + "," + last3;
    }

    static String formatDuration(int mins) {
        if (mins < 60) return mins + "m";
        int h = mins / 60, m = mins % 60;
        return m == 0 ? h + "h" : h + "h " + m + "m";
    }

    static String formatCreated(String iso) {
        if (iso == null || iso.isBlank()) return "—";
        try { return LocalDateTime.parse(iso).format(DISPLAY_DT); }
        catch (Exception e) { return iso.replace('T', ' '); }
    }

    static List<String> sortedSeats(String raw) {
        if (raw == null || raw.isBlank()) return List.of();
        List<String> list = new ArrayList<>();
        for (String p : raw.trim().split("\\s+")) {
            if (!p.isEmpty()) list.add(p);
        }
        list.sort(Comparator.comparingInt((String s) -> s.charAt(0))
                .thenComparingInt(s -> {
                    Integer n = parseIntOrNull(s.length() > 1 ? s.substring(1) : "");
                    return n == null ? 0 : n;
                }));
        return list;
    }

    static String genreClass(String genre) {
        String g = genre.toLowerCase(Locale.ENGLISH);
        if (g.contains("sci")) return "g-scifi";
        if (g.contains("action") || g.contains("thrill")) return "g-action";
        if (g.contains("com")) return "g-comedy";
        if (g.contains("drama") || g.contains("rom")) return "g-drama";
        if (g.contains("horr")) return "g-horror";
        return "g-default";
    }

    static String modeBadgeClass(String mode) {
        if ("Card".equalsIgnoreCase(mode)) return "blue";
        if ("UPI".equalsIgnoreCase(mode)) return "gold";
        return "green";
    }

    static String barcodeBars(int seed) {
        StringBuilder b = new StringBuilder();
        for (int i = 0; i < 38; i++) {
            int v = (Math.abs(seed) * 19 + i * 29) % 7;
            if (v == 2 || v == 5) b.append("<i class='sp'></i>");
            else if (v == 0) b.append("<i class='w3'></i>");
            else if (v == 3 || v == 6) b.append("<i class='w2'></i>");
            else b.append("<i></i>");
        }
        return b.toString();
    }

    static Integer parseIntOrNull(String s) {
        try { return (s == null || s.isBlank()) ? null : Integer.parseInt(s.trim()); }
        catch (NumberFormatException e) { return null; }
    }

    static String val(Map<String, List<String>> m, String key) {
        List<String> v = m.get(key);
        return v == null || v.isEmpty() ? "" : v.get(0);
    }

    static Map<String, List<String>> params(String raw) {
        Map<String, List<String>> m = new HashMap<>();
        if (raw == null || raw.isEmpty()) return m;
        for (String pair : raw.split("&")) {
            int i = pair.indexOf('=');
            String k = URLDecoder.decode(i < 0 ? pair : pair.substring(0, i), StandardCharsets.UTF_8);
            String v = i < 0 ? "" : URLDecoder.decode(pair.substring(i + 1), StandardCharsets.UTF_8);
            m.computeIfAbsent(k, x -> new ArrayList<>()).add(v);
        }
        return m;
    }

    static String enc(String s) { return URLEncoder.encode(s, StandardCharsets.UTF_8); }

    /** Escapes user-provided text so it can never run as HTML or JavaScript (prevents XSS). */
    static String esc(String s) {
        if (s == null) return "";
        return s.replace("&", "&amp;").replace("<", "&lt;").replace(">", "&gt;")
                .replace("\"", "&quot;").replace("'", "&#39;");
    }

    static String escJson(String s) {
        if (s == null) return "";
        return s.replace("\\", "\\\\").replace("\"", "\\\"")
                .replace("\n", "\\n").replace("\r", "\\r").replace("\t", "\\t")
                .replace("<", "\\u003c").replace(">", "\\u003e");
    }

    static void send(HttpExchange ex, int code, String html) throws IOException {
        byte[] bytes = html.getBytes(StandardCharsets.UTF_8);
        ex.getResponseHeaders().set("Content-Type", "text/html; charset=utf-8");
        ex.getResponseHeaders().set("Cache-Control", "no-store");
        ex.sendResponseHeaders(code, bytes.length);
        try (OutputStream os = ex.getResponseBody()) { os.write(bytes); }
    }

    static void sendPdf(HttpExchange ex, int bookingId, byte[] pdf) throws IOException {
        ex.getResponseHeaders().set("Content-Type", "application/pdf");
        ex.getResponseHeaders().set("Content-Disposition",
                "attachment; filename=\"CineBook-Ticket-" + bookingCode(bookingId) + ".pdf\"");
        ex.getResponseHeaders().set("Cache-Control", "no-store");
        ex.sendResponseHeaders(200, pdf.length);
        try (OutputStream os = ex.getResponseBody()) { os.write(pdf); }
    }

    static void redirect(HttpExchange ex, String location, String setCookie) throws IOException {
        if (setCookie != null) ex.getResponseHeaders().add("Set-Cookie", setCookie);
        ex.getResponseHeaders().set("Location", location);
        ex.sendResponseHeaders(303, -1);
        ex.close();
    }
}
