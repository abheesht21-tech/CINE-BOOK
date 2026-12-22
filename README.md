# CineBook

CineBook is a Java and SQLite movie ticket booking project with two interfaces:
a JavaFX desktop app at the repository root and a browser-based app in `web/`.
Both target Java 17 or newer.

## Web app features

- Customer registration and login, with separate customer and administrator views.
- Movie search and genre filters, with showtime browsing.
- Interactive 5-row, 8-seat booking map with unavailable seats marked and a
  10-seat limit per booking.
- Card, UPI, and cash-at-counter demo payment options, with an 18% GST
  breakdown. Payments are validated locally; no payment gateway is connected.
- Booking history, booking cancellation, and digital tickets that can be
  downloaded or printed / saved as PDF.
- An administrator dashboard for managing movies and showtimes, viewing booking
  and revenue metrics, and searching, filtering, and exporting booking reports
  as CSV.
- Responsive dark-cinema styling.

## Run the desktop app

Install JDK 17 or newer and Maven, then run this from the repository root:

```shell
mvn javafx:run
```

## Run the web app

From the repository root, build and start the web app:

```shell
cd web
mvn -q package
```

On Windows:

```shell
java -cp "target/cinebook-web.jar;target/lib/*" WebApp
```

On macOS or Linux:

```shell
java -cp "target/cinebook-web.jar:target/lib/*" WebApp
```

Then open <http://localhost:8080>. The web server uses the `PORT` environment
variable when provided, and otherwise listens on port `8080`. The root
`Dockerfile` builds and runs the web app.

## Accounts and database

Customers can register from the login page. On a new web database, the app
creates an administrator account with username `admin`. Set the
`ADMIN_PASSWORD` environment variable before the first launch to choose its
password; if it is not set, the demo password is `admin123`. Set a strong value
for `ADMIN_PASSWORD` before exposing the app publicly.

Each app creates `movies.db` in its working directory. Keep that file to retain
data, or delete it to reset that app's database.

## Project layout

| Path | Purpose |
|---|---|
| `src/main/java/` | JavaFX desktop app and its business logic |
| `web/src/main/java/` | HTTP web app, web assets, and its business logic |
| `web/pom.xml` | Web app build and SQLite dependency |
| `Dockerfile` | Container build for the web app |
