# Movie Ticket Booking System

A Java Swing desktop application for managing cinema screenings and booking individual seats. Customers can filter movies by genre, choose a seat, preview the total and cancel their own bookings. The schedule editor lets users create, duplicate and remove screenings.

## Run locally

Use a JDK with Java 8 support. The project uses only the Java standard library. In NetBeans, open the repository folder and run the project. The entry point is [BookingWindow](src/cinema/BookingWindow.java).

Alternatively, run these commands from the repository root with the JDK on your PATH.

**Windows PowerShell**

```powershell
New-Item -ItemType Directory -Force out | Out-Null
javac -encoding UTF-8 -d out (Get-ChildItem src/cinema/*.java).FullName
java -cp "out;src" cinema.BookingWindow
```

**Linux or macOS**

```sh
mkdir -p out
javac -encoding UTF-8 -d out src/cinema/*.java
java -cp "out:src" cinema.BookingWindow
```

Keep `src` on the classpath so Swing can load the artwork. On first launch the app creates three screenings for the following day. It saves bookings and screenings in `~/.movie-ticket-lab/cinema-v1.dat`. If the sample shows have already started, schedule a future screening. Only one running instance can use the same data directory.

Profiles are local names with genre preferences stored using Java Preferences. Anyone using the app can switch profiles or edit the schedule. There is no authentication or payment processing.

## Try a booking

Choose a future IMAX screening and select an available seat. Enable the student discount and add a snack. The base price is EGP 160. The 20% discount brings admission to EGP 128, then the snack adds EGP 35 for a total of **EGP 163**. Confirm the booking, check that the seat is unavailable, then cancel it from the same profile to release the seat.

The system rejects overlapping two-hour screenings in the same room and prevents removal of a screening with outstanding bookings.

## Design patterns

| Pattern | Where and why |
| --- | --- |
| Singleton | [TicketBookingSystem](src/cinema/TicketBookingSystem.java) loads the shared schedule on first access. [SessionManager](src/cinema/SessionManager.java) keeps one active profile across views. Both expose `getInstance()` and hide their constructors. |
| Simple Factory | [MovieFactory](src/cinema/MovieFactory.java) and [TheaterFactory](src/cinema/TheaterFactory.java) select concrete classes by genre and room format. The editor and file loader reuse the same creation rules. |
| Prototype | [Showtime.copyAt](src/cinema/Showtime.java) reuses the original movie and room with a new start time and ID. The new screening has its own seat inventory because bookings refer to the screening ID. |
| Decorator | [Ticket.Snack](src/cinema/Ticket.java) wraps a Ticket and extends its price and description. Wrapping admission after calculating the discount keeps the snack at full price. |
| Observer | [BookingWindow](src/cinema/BookingWindow.java) registers a refresh callback with the booking system. After saving a change, the system uses `PropertyChangeSupport` to notify listeners without directly calling Swing components. |

## SOLID principles

| Principle | Application and limits |
| --- | --- |
| Single Responsibility | [CinemaStyle](src/cinema/CinemaStyle.java) handles presentation details while SessionManager tracks profiles. TicketBookingSystem still handles both booking rules and file storage. Separating storage would allow the file format to change independently. |
| Open/Closed | A new ticket extra can wrap Ticket without changing Admission. Offering that extra would still require connecting it to the UI and the `quote` method. |
| Liskov Substitution | Both standard and IMAX rooms satisfy the [Theater](src/cinema/Theater.java) contract. The same seat selection and pricing logic works with either room using its row count and base price. |
| Interface Segregation | The Ticket interface exposes only `price()` and `description()`. Pricing components have no obligation to implement scheduling or persistence operations. |
| Dependency Inversion | Snack depends on the Ticket interface, and the booking system accepts PropertyChangeListener callbacks. This is partial because the window still accesses concrete singletons and the booking system writes directly to disk. |
