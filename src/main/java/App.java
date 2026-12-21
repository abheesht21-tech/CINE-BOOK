import javafx.application.Application;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Node;
import javafx.scene.Scene;
import javafx.scene.control.*;
import javafx.scene.layout.*;
import javafx.stage.Stage;

import java.util.*;

/**
 * PRESENTATION LAYER - JavaFX UI. It never touches SQL; it only calls AuthService / CinemaService.
 * Customers see: Book Tickets, My Bookings.  Admins see: Manage Movies & Shows, Reports.
 */
public class App extends Application {
    private final AuthService auth = new AuthService();
    private final CinemaService cinema = new CinemaService();
    private Stage stage;

    public static void main(String[] args) { launch(args); }

    @Override
    public void start(Stage primaryStage) {
        stage = primaryStage;
        stage.setTitle("CineBook - Movie Ticket Booking");
        try { Database.init(); }
        catch (Exception e) { error("Cannot open the database: " + e.getMessage()); return; }
        showLogin();
    }

    // ================= LOGIN / REGISTER =================
    private void showLogin() {
        TextField user = new TextField();
        user.setPromptText("Username");
        PasswordField pass = new PasswordField();
        pass.setPromptText("Password");
        Button login = new Button("Login"), register = new Button("Create account");
        login.setDefaultButton(true);
        login.setOnAction(e -> {
            try { showMain(auth.login(user.getText(), pass.getText())); }
            catch (AppException ex) { error(ex.getMessage()); }
        });
        register.setOnAction(e -> registerDialog());

        Label title = new Label("CineBook");
        title.setStyle("-fx-font-size: 30px; -fx-font-weight: bold;");
        VBox box = new VBox(10, title, user, pass, new HBox(10, login, register),
                new Label("Demo admin login:  admin / admin123"));
        box.setMaxWidth(300);
        box.setAlignment(Pos.CENTER_LEFT);
        stage.setScene(new Scene(new StackPane(box), 480, 360));
        stage.show();
    }

    private void registerDialog() {
        Dialog<ButtonType> dialog = new Dialog<>();
        dialog.setTitle("Create account");
        TextField name = new TextField(), user = new TextField();
        PasswordField pass = new PasswordField();
        GridPane g = new GridPane();
        g.setHgap(8);
        g.setVgap(8);
        g.setPadding(new Insets(15));
        g.addRow(0, new Label("Full name"), name);
        g.addRow(1, new Label("Username"), user);
        g.addRow(2, new Label("Password"), pass);
        dialog.getDialogPane().setContent(g);
        dialog.getDialogPane().getButtonTypes().addAll(ButtonType.OK, ButtonType.CANCEL);
        dialog.showAndWait().filter(b -> b == ButtonType.OK).ifPresent(b -> {
            try {
                auth.register(name.getText(), user.getText(), pass.getText());
                info("Account created. You can log in now.");
            } catch (AppException ex) { error(ex.getMessage()); }
        });
    }

    // ================= MAIN WINDOW (role based) =================
    private void showMain(User user) {
        TabPane tabs = new TabPane();
        tabs.setTabClosingPolicy(TabPane.TabClosingPolicy.UNAVAILABLE);
        if (user.getRole() == Role.ADMIN) tabs.getTabs().addAll(manageTab(), reportsTab());
        else tabs.getTabs().addAll(bookTab(user), myBookingsTab(user));

        Button logout = new Button("Logout");
        logout.setOnAction(e -> showLogin());
        Region spacer = new Region();
        HBox.setHgrow(spacer, Priority.ALWAYS);
        HBox top = new HBox(10, new Label(user.getFullName() + "  (" + user.getRole() + ")"), spacer, logout);
        top.setPadding(new Insets(8, 12, 8, 12));

        BorderPane root = new BorderPane(tabs);
        root.setTop(top);
        stage.setScene(new Scene(root, 980, 640));
    }

    // ================= CUSTOMER: BOOK TICKETS =================
    private Tab bookTab(User user) {
        ComboBox<Movie> movieBox = new ComboBox<>();
        ComboBox<Show> showBox = new ComboBox<>();
        ComboBox<String> payBox = new ComboBox<>(FXCollections.observableArrayList("Card", "UPI", "Cash"));
        payBox.getSelectionModel().selectFirst();
        TextField detail = new TextField();
        detail.setPromptText("Card number (16 digits)");
        detail.setPrefWidth(220);
        Label total = new Label("Total: Rs.0");
        total.setStyle("-fx-font-weight: bold; -fx-font-size: 15px;");
        SeatGrid grid = new SeatGrid(total);
        Button book = new Button("Pay & Book");

        Runnable loadMovies = () -> {
            try { movieBox.setItems(FXCollections.observableArrayList(cinema.movies())); }
            catch (AppException ex) { error(ex.getMessage()); }
        };
        movieBox.valueProperty().addListener((o, old, m) -> {
            try { showBox.setItems(FXCollections.observableArrayList(m == null ? List.<Show>of() : cinema.shows(m.id()))); }
            catch (AppException ex) { error(ex.getMessage()); }
            grid.load(null);
        });
        showBox.valueProperty().addListener((o, old, s) -> grid.load(s));
        payBox.valueProperty().addListener((o, old, mode) -> {
            detail.setDisable(mode.equals("Cash"));
            detail.setPromptText(mode.equals("Card") ? "Card number (16 digits)" : "UPI ID (name@bank)");
        });

        book.setOnAction(e -> {
            Show show = showBox.getValue();
            if (show == null) { error("Please choose a movie and a show first."); return; }
            try {
                int id = cinema.book(user, show, new ArrayList<>(grid.picked), payBox.getValue(), detail.getText().trim());
                info("Booking confirmed!  ID #" + id + "\nSeats: " + String.join(", ", grid.picked));
                detail.clear();
                grid.load(show);
            } catch (SeatUnavailableException ex) {
                error(ex.getMessage());
                grid.load(show);                                   // refresh so taken seats show as red
            } catch (AppException ex) { error(ex.getMessage()); }
        });

        VBox content = pane(new HBox(10, new Label("Movie"), movieBox, new Label("Show"), showBox),
                new Label("Screen this way ->  [ SCREEN ]   (red = already booked)"), grid,
                new HBox(10, payBox, detail, total, book));
        Tab tab = new Tab("Book Tickets", content);
        tab.setOnSelectionChanged(e -> { if (tab.isSelected()) loadMovies.run(); });
        loadMovies.run();
        return tab;
    }

    /** Clickable 5 x 8 seat map for the selected show. */
    private class SeatGrid extends GridPane {
        final Set<String> picked = new TreeSet<>();
        private final Label total;
        private Show show;

        SeatGrid(Label total) {
            this.total = total;
            setHgap(6);
            setVgap(6);
        }

        void load(Show s) {
            show = s;
            picked.clear();
            getChildren().clear();
            updateTotal();
            if (s == null) return;
            Set<String> taken;
            try { taken = cinema.bookedSeats(s.id()); }
            catch (AppException ex) { error(ex.getMessage()); return; }
            for (int c = 1; c <= 8; c++) add(new Label(String.valueOf(c)), c, 0);
            for (int r = 0; r < 5; r++) {
                add(new Label(String.valueOf((char) ('A' + r))), 0, r + 1);
                for (int c = 1; c <= 8; c++) {
                    String id = "" + (char) ('A' + r) + c;
                    ToggleButton seat = new ToggleButton(id);
                    seat.setPrefWidth(54);
                    if (taken.contains(id)) {
                        seat.setDisable(true);
                        seat.setStyle("-fx-background-color: #e57373;");
                    } else {
                        seat.setOnAction(e -> {
                            if (seat.isSelected()) picked.add(id); else picked.remove(id);
                            updateTotal();
                        });
                    }
                    add(seat, c, r + 1);
                }
            }
        }

        private void updateTotal() {
            total.setText("Total: Rs." + (show == null ? 0 : (int) (show.price() * picked.size())));
        }
    }

    // ================= CUSTOMER: MY BOOKINGS =================
    private Tab myBookingsTab(User user) {
        ListView<Booking> list = new ListView<>();
        Runnable load = () -> {
            try { list.setItems(FXCollections.observableArrayList(cinema.bookingsOf(user.getId()))); }
            catch (AppException ex) { error(ex.getMessage()); }
        };
        Button cancel = new Button("Cancel selected booking");
        cancel.setOnAction(e -> {
            Booking b = list.getSelectionModel().getSelectedItem();
            if (b == null) { error("Select a booking first."); return; }
            try {
                cinema.cancel(b.id(), user.getId());
                info("Booking #" + b.id() + " cancelled. Refund initiated.");
                load.run();
            } catch (AppException ex) { error(ex.getMessage()); }
        });
        Tab tab = new Tab("My Bookings", pane(list, cancel));
        tab.setOnSelectionChanged(e -> { if (tab.isSelected()) load.run(); });
        return tab;
    }

    // ================= ADMIN: MANAGE MOVIES & SHOWS =================
    private Tab manageTab() {
        ListView<Movie> movieList = new ListView<>();
        ComboBox<Movie> showMovie = new ComboBox<>();
        TextField title = field("Title"), genre = field("Genre"), duration = field("Minutes");
        TextField time = field("e.g. Sat 7:30 PM"), price = field("Price");

        Runnable load = () -> {
            try {
                ObservableList<Movie> items = FXCollections.observableArrayList(cinema.movies());
                movieList.setItems(items);
                showMovie.setItems(items);
            } catch (AppException ex) { error(ex.getMessage()); }
        };
        Button addMovie = new Button("Add movie"), delMovie = new Button("Delete selected movie"), addShow = new Button("Add show");

        addMovie.setOnAction(e -> {
            try {
                cinema.addMovie(title.getText(), genre.getText(), duration.getText());
                title.clear(); genre.clear(); duration.clear();
                load.run();
            } catch (AppException ex) { error(ex.getMessage()); }
        });
        delMovie.setOnAction(e -> {
            Movie m = movieList.getSelectionModel().getSelectedItem();
            if (m == null) { error("Select a movie first."); return; }
            Alert ask = new Alert(Alert.AlertType.CONFIRMATION,
                    "Delete \"" + m.title() + "\" with all its shows and bookings?", ButtonType.YES, ButtonType.NO);
            if (ask.showAndWait().orElse(ButtonType.NO) != ButtonType.YES) return;
            try { cinema.deleteMovie(m); load.run(); }
            catch (AppException ex) { error(ex.getMessage()); }
        });
        addShow.setOnAction(e -> {
            try {
                cinema.addShow(showMovie.getValue(), time.getText(), price.getText());
                time.clear(); price.clear();
                info("Show added.");
            } catch (AppException ex) { error(ex.getMessage()); }
        });

        VBox content = pane(new Label("Movies"), movieList, new HBox(10, title, genre, duration, addMovie, delMovie),
                new Label("Add a show"), new HBox(10, showMovie, time, price, addShow));
        Tab tab = new Tab("Manage Movies & Shows", content);
        tab.setOnSelectionChanged(e -> { if (tab.isSelected()) load.run(); });
        load.run();
        return tab;
    }

    // ================= ADMIN: REPORTS =================
    private Tab reportsTab() {
        Label summary = new Label();
        summary.setStyle("-fx-font-size: 18px; -fx-font-weight: bold;");
        ListView<Booking> all = new ListView<>();
        Runnable load = () -> {
            try {
                all.setItems(FXCollections.observableArrayList(cinema.allBookings()));
                summary.setText("Total revenue: Rs." + (int) cinema.revenue() + "    |    Bookings: " + all.getItems().size());
            } catch (AppException ex) { error(ex.getMessage()); }
        };
        Tab tab = new Tab("Reports", pane(summary, all));
        tab.setOnSelectionChanged(e -> { if (tab.isSelected()) load.run(); });
        return tab;
    }

    // ================= small helpers =================
    private static VBox pane(Node... nodes) {
        VBox box = new VBox(12, nodes);
        box.setPadding(new Insets(14));
        return box;
    }

    private static TextField field(String prompt) {
        TextField f = new TextField();
        f.setPromptText(prompt);
        return f;
    }

    private void info(String msg) { new Alert(Alert.AlertType.INFORMATION, msg).showAndWait(); }
    private void error(String msg) { new Alert(Alert.AlertType.ERROR, msg).showAndWait(); }
}
