package cinema;

/** A named room with a fixed row width, capacity and base fare in whole EGP. */
public abstract class Theater {
    public final String name;
    public final int rows, basePrice;
    protected Theater(String name, int rows, int basePrice) {
        this.name = name; this.rows = rows; this.basePrice = basePrice;
    }
    public abstract String format();
    /** Convert a zero-based position into the seat identifier printed on the ticket. */
    public String seat(int index) {
        return "" + (char) ('A' + index / 6) + (index % 6 + 1);
    }
    @Override public String toString() { return name + " (" + format() + ")"; }
}
