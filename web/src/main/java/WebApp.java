import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpServer;

import java.io.IOException;
import java.io.OutputStream;
import java.net.InetSocketAddress;
import java.net.URLDecoder;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.util.*;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.Executors;

/**
 * WEB PRESENTATION LAYER - replaces the JavaFX screens with HTML pages.
 * Uses the JDK's built-in HTTP server, so the only library needed is sqlite-jdbc.
 * Models, Payments, Dao and Services are the same layers as the desktop version.
 */
public class WebApp {
    static final AuthService auth = new AuthService();
    static final CinemaService cinema = new CinemaService();
    static final Map<String, User> sessions = new ConcurrentHashMap<>();   // session id -> logged in user
    static final boolean DEFAULT_ADMIN_PW = System.getenv("ADMIN_PASSWORD") == null;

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
                case "GET /login" -> send(ex, 200, page(null, flash(q) + loginForm()));
                case "POST /login" -> doLogin(ex, f);
                case "GET /register" -> send(ex, 200, page(null, flash(q) + registerForm()));
                case "POST /register" -> doRegister(ex, f);
                case "POST /logout" -> {
                    String sid = cookie(ex);
                    if (sid != null) sessions.remove(sid);
                    redirect(ex, "/login", "sid=; Max-Age=0; Path=/; HttpOnly; SameSite=Lax");
                }
                default -> {
                    if (u == null) redirect(ex, "/login", null);
                    else secured(ex, route, u, q, f);
                }
            }
        } catch (Exception e) {
            e.printStackTrace();
            send(ex, 500, page(null, "<div class='card'>Something went wrong. <a href='/'>Go home</a></div>"));
        }
    }

    static final Set<String> ADMIN_ROUTES = Set.of("GET /admin", "POST /admin/addMovie", "POST /admin/deleteMovie",
            "POST /admin/addShow", "GET /reports");
    static final Set<String> CUSTOMER_ROUTES = Set.of("GET /movies", "GET /show", "POST /book", "GET /bookings", "POST /cancel");

    static void secured(HttpExchange ex, String route, User u, Map<String, List<String>> q, Map<String, List<String>> f) throws Exception {
        boolean admin = u.getRole() == Role.ADMIN;
        if (ADMIN_ROUTES.contains(route) && !admin) { send(ex, 403, page(u, "<div class='card'>Admins only.</div>")); return; }
        if (CUSTOMER_ROUTES.contains(route) && admin) { redirect(ex, "/admin", null); return; }

        switch (route) {
            // ----- customer -----
            case "GET /movies" -> send(ex, 200, page(u, flash(q) + moviesPage()));
            case "GET /show" -> {
                Show s = cinema.showById(Integer.parseInt(val(q, "id")));
                send(ex, 200, page(u, flash(q) + showPage(s, cinema.bookedSeats(s.id()))));
            }
            case "POST /book" -> {
                int showId = Integer.parseInt(val(f, "showId"));
                try {
                    Show s = cinema.showById(showId);
                    int id = cinema.book(u, s, f.getOrDefault("seat", List.of()), val(f, "mode"), val(f, "detail").trim());
                    redirect(ex, "/bookings?t=ok&m=" + enc("Booking confirmed! Your booking ID is #" + id), null);
                } catch (AppException e) {
                    redirect(ex, "/show?id=" + showId + "&t=err&m=" + enc(e.getMessage()), null);
                }
            }
            case "GET /bookings" -> send(ex, 200, page(u, flash(q) + "<h2>My bookings</h2>" + bookingTable(cinema.bookingsOf(u.getId()), true)));
            case "POST /cancel" -> act(ex, "/bookings", () -> {
                cinema.cancel(Integer.parseInt(val(f, "id")), u.getId());
                return "Booking cancelled. Refund initiated.";
            });

            // ----- admin -----
            case "GET /admin" -> send(ex, 200, page(u, flash(q) + adminPage()));
            case "POST /admin/addMovie" -> act(ex, "/admin", () -> {
                cinema.addMovie(val(f, "title"), val(f, "genre"), val(f, "duration"));
                return "Movie added.";
            });
            case "POST /admin/deleteMovie" -> act(ex, "/admin", () -> {
                cinema.deleteMovie(movie(Integer.parseInt(val(f, "id"))));
                return "Movie deleted.";
            });
            case "POST /admin/addShow" -> act(ex, "/admin", () -> {
                cinema.addShow(movie(Integer.parseInt(val(f, "movieId"))), val(f, "time"), val(f, "price"));
                return "Show added.";
            });
            case "GET /reports" -> send(ex, 200, page(u, "<h2>Reports</h2><div class='card'><b>Total revenue: Rs."
                    + (int) cinema.revenue() + "</b></div>" + bookingTable(cinema.allBookings(), false)));

            default -> send(ex, 404, page(u, "<div class='card'>Page not found. <a href='/'>Go home</a></div>"));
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
            send(ex, 401, page(null, flash(e.getMessage(), "err") + loginForm()));
        }
    }

    static void doRegister(HttpExchange ex, Map<String, List<String>> f) throws IOException {
        try {
            auth.register(val(f, "name"), val(f, "username"), val(f, "password"));
            redirect(ex, "/login?t=ok&m=" + enc("Account created. Please log in."), null);
        } catch (AuthException e) {
            send(ex, 400, page(null, flash(e.getMessage(), "err") + registerForm()));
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

    static String loginForm() {
        return "<div class='card narrow'><h2>Login</h2><form method='post' action='/login'>"
                + "<label>Username<input name='username' required></label>"
                + "<label>Password<input type='password' name='password' required></label>"
                + "<button class='btn'>Login</button></form>"
                + "<p class='muted'>New here? <a href='/register'>Create an account</a>"
                + (DEFAULT_ADMIN_PW ? "<br>Demo admin: admin / admin123" : "") + "</p></div>";
    }

    static String registerForm() {
        return "<div class='card narrow'><h2>Create account</h2><form method='post' action='/register'>"
                + "<label>Full name<input name='name' required></label>"
                + "<label>Username<input name='username' required></label>"
                + "<label>Password (6+ characters)<input type='password' name='password' required></label>"
                + "<button class='btn'>Register</button></form>"
                + "<p class='muted'><a href='/login'>Back to login</a></p></div>";
    }

    static String moviesPage() throws AppException {
        StringBuilder b = new StringBuilder("<h2>Now showing</h2>");
        for (Movie m : cinema.movies()) {
            b.append("<div class='card'><h3>").append(esc(m.title())).append("</h3><p class='muted'>")
                    .append(esc(m.genre())).append("  |  ").append(m.duration()).append(" min</p>");
            List<Show> shows = cinema.shows(m.id());
            if (shows.isEmpty()) b.append("<p class='muted'>No shows scheduled.</p>");
            for (Show s : shows)
                b.append("<a class='btn alt' href='/show?id=").append(s.id()).append("'>").append(esc(s.time()))
                        .append(" - Rs.").append((int) s.price()).append("</a> ");
            b.append("</div>");
        }
        return b.toString();
    }

    static String showPage(Show s, Set<String> taken) {
        StringBuilder b = new StringBuilder();
        b.append("<div class='card'><h2>").append(esc(s.movie().title())).append("</h2><p class='muted'>")
                .append(esc(s.time())).append("  |  Rs.").append((int) s.price()).append(" per seat</p>")
                .append("<form method='post' action='/book'><input type='hidden' name='showId' value='").append(s.id()).append("'>")
                .append("<p class='muted'>Screen this way. Red = booked, yellow = your choice.</p><div class='grid'>");
        for (int r = 0; r < 5; r++)
            for (int c = 1; c <= 8; c++) {
                String id = "" + (char) ('A' + r) + c;
                b.append("<label class='seat'><input type='checkbox' name='seat' value='").append(id).append("'")
                        .append(taken.contains(id) ? " disabled" : "").append("><span>").append(id).append("</span></label>");
            }
        b.append("</div><div class='row' style='margin-top:16px'>")
                .append("<label>Payment<select name='mode' id='mode'><option>Card</option><option>UPI</option><option>Cash</option></select></label>")
                .append("<label>Card number or UPI ID<input name='detail' id='detail' placeholder='16-digit card number'></label></div>")
                .append("<p><b id='total'>Total: Rs.0</b></p><button class='btn'>Pay &amp; Book</button></form></div>")
                .append("<script>var price=").append((int) s.price()).append(";var seats=document.querySelectorAll('input[name=seat]');")
                .append("function upd(){var n=0;seats.forEach(function(s){if(s.checked)n++});document.getElementById('total').textContent='Total: Rs.'+(n*price)}")
                .append("seats.forEach(function(s){s.addEventListener('change',upd)});")
                .append("document.getElementById('mode').addEventListener('change',function(e){var d=document.getElementById('detail');")
                .append("d.disabled=e.target.value==='Cash';d.placeholder=e.target.value==='Card'?'16-digit card number':'name@bank'});</script>");
        return b.toString();
    }

    static String bookingTable(List<Booking> list, boolean customerView) {
        StringBuilder b = new StringBuilder("<div class='card'><table><tr><th>ID</th>");
        if (!customerView) b.append("<th>Customer</th>");
        b.append("<th>Movie</th><th>Time</th><th>Seats</th><th>Total</th><th>Paid by</th>");
        b.append(customerView ? "<th></th>" : "").append("</tr>");
        for (Booking x : list) {
            b.append("<tr><td>#").append(x.id()).append("</td>");
            if (!customerView) b.append("<td>").append(esc(x.customer())).append("</td>");
            b.append("<td>").append(esc(x.movie())).append("</td><td>").append(esc(x.time())).append("</td><td>")
                    .append(esc(x.seats())).append("</td><td>Rs.").append((int) x.total()).append("</td><td>").append(esc(x.mode())).append("</td>");
            if (customerView)
                b.append("<td><form method='post' action='/cancel'><input type='hidden' name='id' value='").append(x.id())
                        .append("'><button class='btn alt'>Cancel</button></form></td>");
            b.append("</tr>");
        }
        if (list.isEmpty()) b.append("<tr><td colspan='8' class='muted'>No bookings yet.</td></tr>");
        return b.append("</table></div>").toString();
    }

    static String adminPage() throws AppException {
        List<Movie> movies = cinema.movies();
        StringBuilder b = new StringBuilder("<h2>Manage movies and shows</h2><div class='card'><table>"
                + "<tr><th>Movie</th><th>Genre</th><th>Minutes</th><th></th></tr>");
        for (Movie m : movies)
            b.append("<tr><td>").append(esc(m.title())).append("</td><td>").append(esc(m.genre())).append("</td><td>")
                    .append(m.duration()).append("</td><td><form method='post' action='/admin/deleteMovie' "
                            + "onsubmit=\"return confirm('Delete this movie with its shows and bookings?')\">"
                            + "<input type='hidden' name='id' value='").append(m.id()).append("'><button class='btn alt'>Delete</button></form></td></tr>");
        b.append("</table></div><div class='card'><h3>Add movie</h3><form method='post' action='/admin/addMovie'><div class='row'>"
                + "<label>Title<input name='title' required></label><label>Genre<input name='genre'></label>"
                + "<label>Minutes<input name='duration' required></label></div><button class='btn'>Add movie</button></form></div>"
                + "<div class='card'><h3>Add show</h3><form method='post' action='/admin/addShow'><div class='row'><label>Movie<select name='movieId'>");
        for (Movie m : movies) b.append("<option value='").append(m.id()).append("'>").append(esc(m.title())).append("</option>");
        b.append("</select></label><label>Show time<input name='time' placeholder='Sat 7:30 PM' required></label>"
                + "<label>Price (Rs.)<input name='price' required></label></div><button class='btn'>Add show</button></form></div>");
        return b.toString();
    }

    static String page(User u, String body) {
        String nav = u == null ? "" : (u.getRole() == Role.ADMIN
                ? "<a href='/admin'>Manage</a><a href='/reports'>Reports</a>"
                : "<a href='/movies'>Movies</a><a href='/bookings'>My bookings</a>")
                + "<span class='muted'>" + esc(u.getFullName()) + " (" + u.getRole() + ")</span>"
                + "<form method='post' action='/logout'><button class='btn alt'>Logout</button></form>";
        return "<!DOCTYPE html><html lang='en'><head><meta charset='utf-8'>"
                + "<meta name='viewport' content='width=device-width, initial-scale=1'><title>CineBook</title><style>" + CSS
                + "</style></head><body><nav><span class='brand'>CineBook</span>" + nav + "</nav><main>" + body + "</main></body></html>";
    }

    static final String CSS = """
            :root{--bg:#1b1b2f;--card:#26263d;--ink:#f2f2f6;--mut:#a3a3bd;--red:#e63946;--gold:#f4c95d}
            *{box-sizing:border-box}body{margin:0;font-family:'Segoe UI',Arial,sans-serif;background:var(--bg);color:var(--ink)}
            nav{display:flex;gap:16px;align-items:center;flex-wrap:wrap;padding:12px 24px;background:#12121f}
            nav .brand{font-weight:700;font-size:20px;color:var(--red);margin-right:auto}
            nav a{color:var(--ink);text-decoration:none}nav form{margin:0}
            main{max-width:900px;margin:24px auto;padding:0 16px}a{color:var(--gold)}
            .card{background:var(--card);border-radius:12px;padding:20px;margin-bottom:16px;overflow-x:auto}
            .narrow{max-width:380px;margin:40px auto}
            label{display:block;margin:10px 0;color:var(--mut);font-size:14px}
            input,select{width:100%;padding:10px;margin-top:4px;border-radius:8px;border:1px solid #444;background:#12121f;color:var(--ink)}
            .btn{display:inline-block;background:var(--red);color:#fff;border:0;padding:10px 18px;border-radius:8px;cursor:pointer;font-size:15px;text-decoration:none}
            .btn.alt{background:#3a3a55;color:var(--ink)}
            table{width:100%;border-collapse:collapse}th,td{text-align:left;padding:8px;border-bottom:1px solid #3a3a55;font-size:14px}
            .msg{padding:10px 14px;border-radius:8px;margin-bottom:16px}.ok{background:#1f4d3a}.err{background:#5a2330}
            .muted{color:var(--mut)}
            .grid{display:grid;grid-template-columns:repeat(8,1fr);gap:8px;max-width:520px}
            .seat{margin:0}.seat input{display:none}
            .seat span{display:block;text-align:center;padding:10px 0;border-radius:8px;background:#3a3a55;cursor:pointer;font-size:13px}
            .seat input:checked+span{background:var(--gold);color:#12121f}
            .seat input:disabled+span{background:#a33;cursor:not-allowed;opacity:.7}
            .row{display:flex;gap:12px;flex-wrap:wrap}.row>*{flex:1;min-width:160px}
            """;

    // ================= HELPERS =================
    static Movie movie(int id) throws AppException {
        for (Movie m : cinema.movies()) if (m.id() == id) return m;
        throw new AppException("Movie not found.");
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
        return "<div class='msg " + (type.equals("ok") ? "ok" : "err") + "'>" + esc(msg) + "</div>";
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
        return s.replace("&", "&amp;").replace("<", "&lt;").replace(">", "&gt;").replace("\"", "&quot;").replace("'", "&#39;");
    }

    static void send(HttpExchange ex, int code, String html) throws IOException {
        byte[] bytes = html.getBytes(StandardCharsets.UTF_8);
        ex.getResponseHeaders().set("Content-Type", "text/html; charset=utf-8");
        ex.getResponseHeaders().set("Cache-Control", "no-store");
        ex.sendResponseHeaders(code, bytes.length);
        try (OutputStream os = ex.getResponseBody()) { os.write(bytes); }
    }

    static void redirect(HttpExchange ex, String location, String setCookie) throws IOException {
        if (setCookie != null) ex.getResponseHeaders().add("Set-Cookie", setCookie);
        ex.getResponseHeaders().set("Location", location);
        ex.sendResponseHeaders(303, -1);
        ex.close();
    }
}
