package cinema;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.UUID;

/** A screening reserves a room for a two-hour slot. The ID survives schedule reloads. */
public final class Showtime {
    public final String id;
    public final Movie movie;
    public final Theater room;
    public final LocalDateTime start;
    public Showtime(String id, Movie movie, Theater room, LocalDateTime start) {
        this.id = id; this.movie = movie; this.room = room; this.start = start;
    }
    /** Prototype: share immutable film and room details, but never copy the booking identity. */
    public Showtime copyAt(LocalDateTime newStart) {
        return new Showtime(UUID.randomUUID().toString(), movie, room, newStart);
    }

    @Override public String toString() {
        return start.format(DateTimeFormatter.ofPattern("dd MMM yyyy  HH:mm")) + "   " + movie + "   /   " + room;
    }
}
