package cinema;

import java.beans.PropertyChangeListener;
import java.beans.PropertyChangeSupport;
import java.io.*;
import java.nio.channels.*;
import java.nio.file.*;
import java.time.LocalDateTime;
import java.util.*;
import java.util.stream.Collectors;

/** Owns the schedule and all confirmed seats. Swing invokes its operations on the event thread. */
public final class TicketBookingSystem {
    private static TicketBookingSystem instance;
    private final List<Showtime> shows = new ArrayList<>();
    private final List<Booking> bookings = new ArrayList<>();
    private final PropertyChangeSupport changes = new PropertyChangeSupport(this);
    private final Path file;
    private final FileChannel lockChannel;
    private final FileLock lock;

    /** Only publish a fully loaded instance. A file lock prevents another process overwriting sales. */
    public static synchronized TicketBookingSystem getInstance() throws IOException {
        if (instance == null) instance = new TicketBookingSystem();
        return instance;
    }
    private TicketBookingSystem() throws IOException {
        Path dir = Paths.get(System.getProperty("cinema.data", System.getProperty("user.home") + "/.movie-ticket-lab"));
        Files.createDirectories(dir);
        file = dir.resolve("cinema-v1.dat");
        lockChannel = FileChannel.open(dir.resolve("cinema.lock"), StandardOpenOption.CREATE, StandardOpenOption.WRITE);
        try {
            lock = lockChannel.tryLock();
            if (lock == null) throw new IOException("Close the other running copy before opening this one.");
            if (Files.exists(file)) load();
            else {
                LocalDateTime first = LocalDateTime.now().plusDays(1).toLocalDate().atTime(16, 0);
                shows.add(new Showtime("first", MovieFactory.create("Action", "Night Relay"), TheaterFactory.create("IMAX", "Nile"), first));
                shows.add(new Showtime("second", MovieFactory.create("Comedy", "Table for Two"), TheaterFactory.create("Cinema Hall", "Garden"), first));
                shows.add(new Showtime("third", MovieFactory.create("Drama", "Letters Home"), TheaterFactory.create("Cinema Hall", "Garden"), first.plusHours(3)));
                save();
            }
        } catch (IOException | RuntimeException ex) {
            lockChannel.close();
            throw ex;
        }
    }
    /** Observer registration lets a view refresh after any successful mutation. */
    public void observe(PropertyChangeListener listener) { changes.addPropertyChangeListener(listener); }
    public List<Showtime> shows() {
        return shows.stream().sorted(Comparator.comparing(s -> s.start)).collect(Collectors.toList());
    }
    public List<Booking> bookings(String customer) {
        return bookings.stream().filter(b -> b.customer.equals(customer)).collect(Collectors.toList());
    }
    public boolean occupied(String showId, String seat) {
        return bookings.stream().anyMatch(b -> b.showId.equals(showId) && b.seat.equals(seat));
    }
    public Showtime show(String id) {
        return shows.stream().filter(s -> s.id.equals(id)).findFirst().orElseThrow(() -> new IllegalArgumentException("Unknown screening."));
    }
    /** Reuse named rooms across shows and reject overlapping two-hour slots in one room. */
    public void schedule(Movie movie, Theater room, LocalDateTime start) throws IOException {
        addScreening(new Showtime(UUID.randomUUID().toString(), movie, room, start));
    }

    /** Prototype copies pass through the same room and date checks as new shows. */
    public void repeat(String showId, LocalDateTime start) throws IOException {
        addScreening(show(showId).copyAt(start));
    }

    private void addScreening(Showtime added) throws IOException {
        LocalDateTime start = added.start;
        Theater room = added.room;
        if (!start.isAfter(LocalDateTime.now())) throw new IllegalArgumentException("Choose a future showtime.");
        for (Showtime other : shows) {
            if (!other.room.name.equalsIgnoreCase(room.name)) continue;
            if (!other.room.format().equals(room.format())) throw new IllegalArgumentException("This room already uses a different format.");
            if (start.isBefore(other.start.plusHours(2)) && other.start.isBefore(start.plusHours(2)))
                throw new IllegalArgumentException("This room has another screening during that two-hour slot.");
        }
        shows.add(added);
        commit(() -> shows.remove(added));
    }
    public void removeShow(String id) throws IOException {
        if (bookings.stream().anyMatch(b -> b.showId.equals(id))) throw new IllegalArgumentException("Cancel this show's bookings first.");
        Showtime removed = show(id);
        shows.remove(removed);
        commit(() -> shows.add(removed));
    }
    /** The preview and the final booking use the same composition of pricing rules. */
    public Ticket quote(Showtime show, boolean student, boolean snack) {
        Ticket ticket = new Ticket.Admission(show.room, student);
        return snack ? new Ticket.Snack(ticket) : ticket;
    }
    public Booking book(String customer, String id, String seat, boolean student, boolean snack) throws IOException {
        Showtime screening = show(id);
        if (!screening.start.isAfter(LocalDateTime.now())) throw new IllegalArgumentException("This show has started.");
        boolean valid = false;
        for (int i = 0; i < screening.room.rows * 6; i++) valid |= screening.room.seat(i).equals(seat);
        if (!valid || occupied(id, seat)) throw new IllegalArgumentException("Select an available seat.");
        Ticket ticket = quote(screening, student, snack);
        Booking receipt = new Booking(UUID.randomUUID().toString(), customer, id, seat, ticket.description(), ticket.price());
        bookings.add(receipt);
        commit(() -> bookings.remove(receipt));
        return receipt;
    }
    public void cancel(String customer, String bookingId) throws IOException {
        Booking selected = bookings(customer).stream().filter(b -> b.id.equals(bookingId)).findFirst()
                .orElseThrow(() -> new IllegalArgumentException("Choose a booking from this profile."));
        bookings.remove(selected);
        commit(() -> bookings.add(selected));
    }
    /** Notify observers only after durable replacement. Undo the memory change on write failure. */
    private void commit(Runnable undo) throws IOException {
        try { save(); } catch (IOException ex) { undo.run(); throw ex; }
        changes.firePropertyChange("catalog", false, true);
    }
    private void save() throws IOException {
        Path temp = file.resolveSibling("cinema.tmp");
        try (DataOutputStream out = new DataOutputStream(new BufferedOutputStream(Files.newOutputStream(temp)))) {
            out.writeUTF("CINEMA1");
            out.writeInt(shows.size());
            for (Showtime s : shows) {
                out.writeUTF(s.id); out.writeUTF(s.movie.genre()); out.writeUTF(s.movie.title);
                out.writeUTF(s.room.format()); out.writeUTF(s.room.name); out.writeUTF(s.start.toString());
            }
            out.writeInt(bookings.size());
            for (Booking b : bookings) {
                out.writeUTF(b.id); out.writeUTF(b.customer); out.writeUTF(b.showId);
                out.writeUTF(b.seat); out.writeUTF(b.fare); out.writeInt(b.total);
            }
        }
        Files.move(temp, file, StandardCopyOption.ATOMIC_MOVE, StandardCopyOption.REPLACE_EXISTING);
    }
    /** Recreate polymorphic movie and room objects through the same factories used by the editor. */
    private void load() throws IOException {
        try (DataInputStream in = new DataInputStream(new BufferedInputStream(Files.newInputStream(file)))) {
            if (!in.readUTF().equals("CINEMA1")) throw new IOException("Unrecognized cinema file.");
            int count = in.readInt();
            for (int i = 0; i < count; i++) shows.add(new Showtime(in.readUTF(),
                    MovieFactory.create(in.readUTF(), in.readUTF()), TheaterFactory.create(in.readUTF(), in.readUTF()),
                    LocalDateTime.parse(in.readUTF())));
            count = in.readInt();
            for (int i = 0; i < count; i++) bookings.add(new Booking(in.readUTF(), in.readUTF(), in.readUTF(),
                    in.readUTF(), in.readUTF(), in.readInt()));
        }
    }
}
