# CampusIT Support Center

COMP 371 — Object Oriented Modeling and Design | Fall 2026 | Individual project | Prasoon Tyagi

CampusIT is a JavaFX desktop prototype for campus IT support: students submit, view, close and reopen tickets; staff assign and resolve requests. Priority is calculated automatically, and MongoDB stores tickets and history.

## Requirements
- JDK 21.0.9 (development version); Maven 3.x; network access to MongoDB Atlas or a local MongoDB deployment.
- Maven resolves JavaFX 21.0.9, MongoDB sync driver 5.6.0 and JUnit 5.11.4.

## Build and test
From the project root, confirm `java -version` and `mvn -version` use JDK 21. Run `mvn clean test` (24 tests in the submitted implementation) and `mvn clean package`.

## MongoDB configuration
Create an Atlas cluster (free tier is sufficient), create a database user with read/write access to `campus_it_support`, authorize your current IP, and obtain a Java Sync Driver connection URI. Alternatively, use a local MongoDB server with an appropriate URI. The database and `tickets` collection are created on first successful insertion. No sample data is required. Never commit credentials.

In macOS zsh, use the following in the terminal that will launch the app (paste your own connection URI when prompted; it will not display):

```zsh
read -rs "MONGODB_URI?MongoDB URI: "
echo
export MONGODB_URI
mvn javafx:run
```

On Windows PowerShell, set `$env:MONGODB_URI` securely for that session before running `mvn javafx:run`. A local unauthenticated development server, if configured, may use `mongodb://localhost:27017`. Do not expose it to the network.

## Using CampusIT
1. Choose Student portal and enter a simulated ID such as ST1001. Submit a ticket with subject, description, category, impact and severity.
2. Switch workspace to IT staff, enter IT2001, assign the ticket to IT2001 and resolve it with notes.
3. Return to ST1001 to reopen with a reason or confirm closure. Search, filter and open details/history.
4. Exit and restart in the same configured terminal to retrieve stored tickets.

## Architecture
`ui` calls `TicketService`; `model` owns ticket rules; `strategy` calculates priority; `state` controls allowed transitions; `repository` isolates persistence. MongoConfig configures the client. Tests use an in-memory repository or document mapping without needing Atlas. See documentation.pdf for UML, decisions and traceability.

## Limitations
Simulated identifiers are not authentication. Single running desktop instance; no concurrent update control. MongoDB network calls are synchronous.

## Required submission links
- Git repository URL: https://github.com/prasoontyagi07/campus-it-support
- Technical demonstration video URL: https://www.youtube.com/watch?v=zR6yoGGHvlM