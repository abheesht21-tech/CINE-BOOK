# CineBook - Movie Ticket Booking System (Java, JavaFX, SQLite)

## Run it
1. Install JDK 17 or newer (JDK 21 recommended) and Maven (IntelliJ and Antigravity can handle Maven for you).
2. Open this folder in your IDE.
3. In a terminal inside this folder run:

       mvn javafx:run

   (First run downloads libraries and takes a few minutes.)
   Or press Run on `Launcher.java` in your IDE.

## Login
- Admin: `admin` / `admin123`
- Customer: click "Create account"

## Structure
| File | Layer |
|---|---|
| App.java | JavaFX screens (presentation) |
| Services.java | Business rules and validation |
| Dao.java | All SQL (data access) |
| Models.java | User/Admin/Customer, exceptions, records |
| Payments.java | Abstract Payment + Card/UPI/Cash + factory |

The database file `movies.db` is created automatically on first run. Delete it to reset all data.

## Run in VS Code
1. Install JDK 17+ and Maven, plus the "Extension Pack for Java" in VS Code.
2. File > Open Folder > choose this folder (the one with pom.xml). Wait for the Java extension to finish loading.
3. Open the terminal (Ctrl + `) and run:

       mvn javafx:run

   Or open the Run and Debug panel (Ctrl+Shift+D) and press Run CineBook.
