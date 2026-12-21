package cinema;

/** Immutable receipt linking a customer and seat to a screening, with the price paid. */
public final class Booking {
    public final String id, customer, showId, seat, fare;
    public final int total;
    public Booking(String id, String customer, String showId, String seat, String fare, int total) {
        this.id = id; this.customer = customer; this.showId = showId;
        this.seat = seat; this.fare = fare; this.total = total;
    }
}
